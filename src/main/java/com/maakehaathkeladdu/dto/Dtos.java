package com.maakehaathkeladdu.dto;

import com.maakehaathkeladdu.model.OrderStatus;
import com.maakehaathkeladdu.model.PaymentMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;

/** Request and response shapes for the REST API. */
public final class Dtos {
    private Dtos() {}

    // ----- products -----
    public record VariantDto(Long id, String label, int weightGrams, int price) {}

    public record ReviewDto(String author, int rating, String comment, Instant createdAt) {}

    public record ProductDto(Long id, String name, String category, String description, String ingredients,
                             String benefits, String shelfLife, String colorHex, String imageUrl,
                             boolean inStock, boolean active, List<VariantDto> variants,
                             double avgRating, int reviewCount, List<ReviewDto> reviews) {}

    public record VariantRequest(Long id,
                                 @NotBlank @Size(max = 60) String label,
                                 @Min(1) @Max(100000) int weightGrams,
                                 @Min(1) @Max(1000000) int price) {}

    public record ProductRequest(@NotBlank @Size(max = 120) String name,
                                 @NotBlank String category,
                                 @Size(max = 1000) String description,
                                 @Size(max = 1000) String ingredients,
                                 @Size(max = 1000) String benefits,
                                 @Size(max = 200) String shelfLife,
                                 @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "Colour must look like #E0A030") String colorHex,
                                 @Size(max = 500) @Pattern(regexp = "^(https?://\\S+)?$", message = "Image URL must start with http:// or https://") String imageUrl,
                                 Boolean inStock,
                                 @NotEmpty(message = "Add at least one weight option") List<@Valid VariantRequest> variants) {}

    public record StockRequest(boolean inStock) {}

    public record ReviewRequest(@NotBlank @Size(max = 80) String author,
                                @Min(1) @Max(5) int rating,
                                @Size(max = 500) String comment) {}

    // ----- settings -----
    public record SettingsDto(String shopName, String whatsappNumber, String upiId,
                              int freeDeliveryThreshold, int deliveryFee) {}

    public record SettingsRequest(
            @Pattern(regexp = "^\\d{10,15}$", message = "WhatsApp number must be digits only with country code, e.g. 919876543210") String whatsappNumber,
            @Pattern(regexp = "^[\\w.\\-]{2,}@[a-zA-Z]{2,}$", message = "Enter a valid UPI ID such as name@bank") String upiId,
            @Min(0) @Max(1000000) int freeDeliveryThreshold,
            @Min(0) @Max(10000) int deliveryFee,
            @Pattern(regexp = "^(\\d{4,8})?$", message = "PIN must be 4 to 8 digits") String newPin) {}

    // ----- auth -----
    public record LoginRequest(String pin) {}

    public record LoginResponse(String token) {}

    // ----- orders -----
    public record OrderItemRequest(@NotNull Long variantId, @Min(1) @Max(50) int quantity) {}

    public record OrderRequest(@NotBlank @Size(max = 80) String name,
                               @NotBlank @Pattern(regexp = "^\\d{10}$", message = "Enter a 10-digit mobile number") String phone,
                               @NotBlank @Size(max = 500) String address,
                               @NotNull PaymentMode paymentMode,
                               @Size(max = 500) String note,
                               @NotEmpty(message = "Your cart is empty") List<@Valid OrderItemRequest> items) {}

    public record OrderItemDto(String productName, String variantLabel, int unitPrice, int quantity, int lineTotal) {}

    /** What a customer sees when tracking: no address or phone. */
    public record PublicOrderDto(String orderCode, OrderStatus status, String statusLabel, Instant createdAt,
                                 PaymentMode paymentMode, int subtotal, int deliveryFee, int total,
                                 List<OrderItemDto> items) {}

    public record OrderPlacedDto(PublicOrderDto order, String whatsappUrl) {}

    /** Full order for the seller dashboard. */
    public record AdminOrderDto(Long id, String orderCode, String customerName, String phone, String address,
                                PaymentMode paymentMode, String note, int subtotal, int deliveryFee, int total,
                                OrderStatus status, Instant createdAt, List<OrderItemDto> items) {}

    public record StatusRequest(@NotNull OrderStatus status) {}

    public record StatsDto(long totalOrders, long pendingOrders, long revenue, long deliveredRevenue, long customers) {}

    public record CustomerDto(Long id, String name, String phone, String address, int totalOrders,
                              long totalSpend, Instant lastOrderAt) {}
}
