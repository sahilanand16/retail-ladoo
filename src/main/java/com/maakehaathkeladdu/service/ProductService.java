package com.maakehaathkeladdu.service;

import com.maakehaathkeladdu.dto.Dtos.*;
import com.maakehaathkeladdu.model.*;
import com.maakehaathkeladdu.repo.ProductRepository;
import com.maakehaathkeladdu.repo.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository products;
    private final ReviewRepository reviews;

    @Transactional(readOnly = true)
    public List<ProductDto> list(String category, String q, String sort, boolean includeInactive) {
        List<Product> all = includeInactive ? products.findAllByOrderByIdAsc() : products.findByActiveTrueOrderByIdAsc();
        String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        Comparator<Product> byPrice = Comparator.comparingInt(ProductService::minPrice);
        Comparator<Product> order = "price_asc".equals(sort) ? byPrice
                : "price_desc".equals(sort) ? byPrice.reversed()
                : Comparator.comparing(Product::getId);

        return all.stream()
                .filter(p -> category == null || category.isBlank() || category.equals("All") || category.equals(p.getCategory()))
                .filter(p -> needle.isEmpty() || matches(p, needle))
                .sorted(order)
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductDto get(Long id, boolean includeInactive) {
        Product p = find(id);
        if (!p.isActive() && !includeInactive) throw notFound();
        return toDto(p);
    }

    @Transactional
    public ProductDto create(ProductRequest r) {
        Product p = new Product();
        apply(p, r);
        return toDto(products.save(p));
    }

    @Transactional
    public ProductDto update(Long id, ProductRequest r) {
        Product p = find(id);
        apply(p, r);
        return toDto(products.save(p));
    }

    @Transactional
    public ProductDto setStock(Long id, boolean inStock) {
        Product p = find(id);
        p.setInStock(inStock);
        return toDto(p);
    }

    @Transactional
    public ReviewDto addReview(Long productId, ReviewRequest r) {
        Product p = find(productId);
        if (!p.isActive()) throw notFound();
        Review rv = new Review();
        rv.setProductId(productId);
        rv.setAuthor(r.author().trim());
        rv.setRating(r.rating());
        rv.setComment(r.comment() == null ? null : r.comment().trim());
        return toReviewDto(reviews.save(rv));
    }

    // ---- helpers ----
    private Product find(Long id) {
        return products.findById(id).orElseThrow(ProductService::notFound);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
    }

    private static int minPrice(Product p) {
        return p.getVariants().stream().mapToInt(ProductVariant::getPrice).min().orElse(0);
    }

    private static boolean matches(Product p, String needle) {
        return Arrays.stream(new String[]{p.getName(), p.getCategory(), p.getDescription(), p.getIngredients()})
                .anyMatch(s -> s != null && s.toLowerCase(Locale.ROOT).contains(needle));
    }

    private void apply(Product p, ProductRequest r) {
        if (!Categories.ALL.contains(r.category())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose one of the listed categories");
        }
        p.setName(r.name().trim());
        p.setCategory(r.category());
        p.setDescription(blankToNull(r.description()));
        p.setIngredients(blankToNull(r.ingredients()));
        p.setBenefits(blankToNull(r.benefits()));
        p.setShelfLife(blankToNull(r.shelfLife()));
        if (r.colorHex() != null && !r.colorHex().isBlank()) p.setColorHex(r.colorHex());
        p.setImageUrl(blankToNull(r.imageUrl()));
        if (r.inStock() != null) p.setInStock(r.inStock());

        Map<Long, ProductVariant> existing = new HashMap<>();
        for (ProductVariant v : p.getVariants()) existing.put(v.getId(), v);

        List<ProductVariant> next = new ArrayList<>();
        for (VariantRequest vr : r.variants()) {
            ProductVariant v = vr.id() != null && existing.containsKey(vr.id()) ? existing.get(vr.id()) : new ProductVariant();
            v.setProduct(p);
            v.setLabel(vr.label().trim());
            v.setWeightGrams(vr.weightGrams());
            v.setPrice(vr.price());
            next.add(v);
        }
        p.getVariants().clear();
        p.getVariants().addAll(next);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private ProductDto toDto(Product p) {
        List<ReviewDto> rvs = reviews.findByProductIdOrderByCreatedAtDesc(p.getId()).stream().map(this::toReviewDto).toList();
        double avg = rvs.stream().mapToInt(ReviewDto::rating).average().orElse(0);
        List<VariantDto> vs = p.getVariants().stream()
                .sorted(Comparator.comparingInt(ProductVariant::getWeightGrams))
                .map(v -> new VariantDto(v.getId(), v.getLabel(), v.getWeightGrams(), v.getPrice()))
                .collect(Collectors.toList());
        return new ProductDto(p.getId(), p.getName(), p.getCategory(), p.getDescription(), p.getIngredients(),
                p.getBenefits(), p.getShelfLife(), p.getColorHex(), p.getImageUrl(), p.isInStock(), p.isActive(),
                vs, Math.round(avg * 10.0) / 10.0, rvs.size(), rvs);
    }

    private ReviewDto toReviewDto(Review r) {
        return new ReviewDto(r.getAuthor(), r.getRating(), r.getComment(), r.getCreatedAt());
    }
}
