package com.maakehaathkeladdu.service;

import com.maakehaathkeladdu.dto.Dtos.*;
import com.maakehaathkeladdu.model.*;
import com.maakehaathkeladdu.repo.CustomerRepository;
import com.maakehaathkeladdu.repo.OrderRepository;
import com.maakehaathkeladdu.repo.VariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orders;
    private final VariantRepository variants;
    private final CustomerRepository customers;
    private final SettingsService settingsService;

    /** Prices are always recalculated on the server; the browser's cart totals are never trusted. */
    @Transactional
    public OrderPlacedDto place(OrderRequest r) {
        ShopSettings settings = settingsService.get();

        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (OrderItemRequest it : r.items()) quantities.merge(it.variantId(), it.quantity(), Integer::sum);

        CustomerOrder order = new CustomerOrder();
        int subtotal = 0;
        for (Map.Entry<Long, Integer> e : quantities.entrySet()) {
            ProductVariant v = variants.findById(e.getKey())
                    .orElseThrow(() -> bad("An item in your cart is no longer available. Please refresh the page."));
            Product p = v.getProduct();
            if (!p.isActive() || !p.isInStock()) throw bad(p.getName() + " is out of stock right now.");
            int qty = e.getValue();
            if (qty > 50) throw bad("Please contact us on WhatsApp for bulk orders above 50 packs.");

            OrderItem item = new OrderItem();
            item.setProductName(p.getName());
            item.setVariantLabel(v.getLabel());
            item.setUnitPrice(v.getPrice());
            item.setQuantity(qty);
            item.setLineTotal(v.getPrice() * qty);
            order.addItem(item);
            subtotal += item.getLineTotal();
        }

        int fee = subtotal >= settings.getFreeDeliveryThreshold() ? 0 : settings.getDeliveryFee();
        int total = subtotal + fee;
        Instant now = Instant.now();
        String name = r.name().trim();
        String address = r.address().trim();

        Customer customer = customers.findByPhone(r.phone()).orElseGet(() -> {
            Customer c = new Customer();
            c.setPhone(r.phone());
            c.setFirstOrderAt(now);
            return c;
        });
        customer.setName(name);
        customer.setAddress(address);
        customer.setTotalOrders(customer.getTotalOrders() + 1);
        customer.setTotalSpend(customer.getTotalSpend() + total);
        customer.setLastOrderAt(now);
        customers.save(customer);

        order.setCustomer(customer);
        order.setCustomerName(name);
        order.setPhone(r.phone());
        order.setAddress(address);
        order.setPaymentMode(r.paymentMode());
        order.setNote(r.note() == null || r.note().isBlank() ? null : r.note().trim());
        order.setSubtotal(subtotal);
        order.setDeliveryFee(fee);
        order.setTotal(total);
        order.setCreatedAt(now);

        orders.save(order);
        order.setOrderCode("LAD-" + (1000 + order.getId()));

        return new OrderPlacedDto(toPublic(order), whatsappUrl(settings, order));
    }

    @Transactional(readOnly = true)
    public List<PublicOrderDto> track(String query) {
        String q = query == null ? "" : query.trim();
        if (q.matches("\\d{10}")) {
            return orders.findTop10ByPhoneOrderByCreatedAtDesc(q).stream().map(this::toPublic).toList();
        }
        String code = q.toUpperCase().replaceAll("\\s", "");
        if (code.matches("\\d{4,}")) code = "LAD-" + code;
        if (!code.startsWith("LAD-")) return List.of();
        return orders.findByOrderCode(code).map(o -> List.of(toPublic(o))).orElse(List.of());
    }

    // ---------- admin ----------
    @Transactional(readOnly = true)
    public List<AdminOrderDto> listAll() {
        return orders.findAllByOrderByCreatedAtDesc().stream().map(this::toAdmin).toList();
    }

    @Transactional
    public AdminOrderDto updateStatus(Long id, OrderStatus status) {
        CustomerOrder o = orders.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        o.setStatus(status);
        return toAdmin(o);
    }

    @Transactional(readOnly = true)
    public StatsDto stats() {
        return new StatsDto(orders.count(), orders.countByStatusNot(OrderStatus.DELIVERED),
                orders.sumRevenue(), orders.sumDeliveredRevenue(), customers.count());
    }

    // ---------- mapping ----------
    private static ResponseStatusException bad(String msg) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg);
    }

    private List<OrderItemDto> items(CustomerOrder o) {
        return o.getItems().stream()
                .map(i -> new OrderItemDto(i.getProductName(), i.getVariantLabel(), i.getUnitPrice(), i.getQuantity(), i.getLineTotal()))
                .toList();
    }

    private PublicOrderDto toPublic(CustomerOrder o) {
        return new PublicOrderDto(o.getOrderCode(), o.getStatus(), o.getStatus().getLabel(), o.getCreatedAt(),
                o.getPaymentMode(), o.getSubtotal(), o.getDeliveryFee(), o.getTotal(), items(o));
    }

    private AdminOrderDto toAdmin(CustomerOrder o) {
        return new AdminOrderDto(o.getId(), o.getOrderCode(), o.getCustomerName(), o.getPhone(), o.getAddress(),
                o.getPaymentMode(), o.getNote(), o.getSubtotal(), o.getDeliveryFee(), o.getTotal(),
                o.getStatus(), o.getCreatedAt(), items(o));
    }

    private String whatsappUrl(ShopSettings s, CustomerOrder o) {
        StringBuilder sb = new StringBuilder();
        sb.append("*New order ").append(o.getOrderCode()).append("*\n");
        sb.append(s.getShopName()).append("\n\n");
        sb.append("Name: ").append(o.getCustomerName()).append("\n");
        sb.append("Mobile: ").append(o.getPhone()).append("\n");
        sb.append("Address: ").append(o.getAddress()).append("\n\n");
        sb.append("Items:\n");
        int n = 1;
        for (OrderItem i : o.getItems()) {
            sb.append(n++).append(". ").append(i.getProductName()).append(" (").append(i.getVariantLabel())
                    .append(") x ").append(i.getQuantity()).append(" = Rs. ").append(i.getLineTotal()).append("\n");
        }
        sb.append("\nSubtotal: Rs. ").append(o.getSubtotal());
        sb.append("\nDelivery: ").append(o.getDeliveryFee() == 0 ? "FREE" : "Rs. " + o.getDeliveryFee());
        sb.append("\n*Total: Rs. ").append(o.getTotal()).append("*");
        sb.append("\nPayment: ").append(o.getPaymentMode().getLabel());
        if (o.getNote() != null) sb.append("\nNote: ").append(o.getNote());

        String number = s.getWhatsappNumber() == null ? "" : s.getWhatsappNumber().replaceAll("\\D", "");
        String text = URLEncoder.encode(sb.toString(), StandardCharsets.UTF_8).replace("+", "%20");
        return "https://wa.me/" + number + "?text=" + text;
    }
}
