package com.maakehaathkeladdu.web;

import com.maakehaathkeladdu.dto.Dtos.*;
import com.maakehaathkeladdu.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminAuthService auth;
    private final OrderService orders;
    private final CustomerService customers;
    private final ProductService products;
    private final SettingsService settings;

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest body, HttpServletRequest req) {
        return new LoginResponse(auth.login(body.pin(), req.getRemoteAddr()));
    }

    @PostMapping("/logout")
    public void logout(@RequestHeader(AdminAuthInterceptor.HEADER) String token) {
        auth.logout(token);
    }

    // ----- orders -----
    @GetMapping("/stats")
    public StatsDto stats() {
        return orders.stats();
    }

    @GetMapping("/orders")
    public List<AdminOrderDto> orders() {
        return orders.listAll();
    }

    @PatchMapping("/orders/{id}/status")
    public AdminOrderDto updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest body) {
        return orders.updateStatus(id, body.status());
    }

    // ----- customers -----
    @GetMapping("/customers")
    public List<CustomerDto> customers() {
        return customers.list();
    }

    @GetMapping("/customers/export")
    public ResponseEntity<byte[]> exportCustomers() {
        byte[] csv = customers.exportCsv().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("customers.csv").build().toString())
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv);
    }

    // ----- products -----
    @GetMapping("/products")
    public List<ProductDto> products() {
        return products.list(null, null, null, true);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductDto createProduct(@Valid @RequestBody ProductRequest body) {
        return products.create(body);
    }

    @PutMapping("/products/{id}")
    public ProductDto updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest body) {
        return products.update(id, body);
    }

    @PatchMapping("/products/{id}/stock")
    public ProductDto setStock(@PathVariable Long id, @RequestBody StockRequest body) {
        return products.setStock(id, body.inStock());
    }

    // ----- settings -----
    @GetMapping("/settings")
    public SettingsDto settings() {
        return settings.getDto();
    }

    @PutMapping("/settings")
    public SettingsDto updateSettings(@Valid @RequestBody SettingsRequest body) {
        return settings.update(body);
    }
}
