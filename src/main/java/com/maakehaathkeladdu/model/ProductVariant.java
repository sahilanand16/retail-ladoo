package com.maakehaathkeladdu.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class ProductVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    /** Display label such as "500g", "1kg" or "750g combo". */
    @Column(nullable = false, length = 60)
    private String label;

    private int weightGrams;

    /** Price in whole rupees. */
    private int price;
}
