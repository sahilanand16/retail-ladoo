package com.maakehaathkeladdu.web;

import com.maakehaathkeladdu.dto.Dtos.*;
import com.maakehaathkeladdu.model.Categories;
import com.maakehaathkeladdu.service.OrderService;
import com.maakehaathkeladdu.service.ProductService;
import com.maakehaathkeladdu.service.SettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PublicController {

    private final ProductService products;
    private final OrderService orders;
    private final SettingsService settings;

    @GetMapping("/categories")
    public List<String> categories() {
        return Categories.ALL;
    }

    @GetMapping("/products")
    public List<ProductDto> products(@RequestParam(required = false) String category,
                                     @RequestParam(required = false) String q,
                                     @RequestParam(required = false) String sort) {
        return products.list(category, q, sort, false);
    }

    @GetMapping("/products/{id}")
    public ProductDto product(@PathVariable Long id) {
        return products.get(id, false);
    }

    @PostMapping("/products/{id}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto addReview(@PathVariable Long id, @Valid @RequestBody ReviewRequest body) {
        return products.addReview(id, body);
    }

    @GetMapping("/settings")
    public SettingsDto settings() {
        return settings.getDto();
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderPlacedDto placeOrder(@Valid @RequestBody OrderRequest body) {
        return orders.place(body);
    }

    @GetMapping("/orders/track")
    public List<PublicOrderDto> track(@RequestParam String q) {
        return orders.track(q);
    }
}
