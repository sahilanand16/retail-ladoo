package com.maakehaathkeladdu.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(length = 1000)
    private String description;

    @Column(length = 1000)
    private String ingredients;

    @Column(length = 1000)
    private String benefits;

    @Column(length = 200)
    private String shelfLife;

    /** Colour used to draw the laddu on the storefront when no photo URL is set. */
    @Column(length = 7)
    private String colorHex = "#E0A030";

    @Column(length = 500)
    private String imageUrl;

    private boolean inStock = true;

    private boolean active = true;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("weightGrams ASC")
    private List<ProductVariant> variants = new ArrayList<>();
}
