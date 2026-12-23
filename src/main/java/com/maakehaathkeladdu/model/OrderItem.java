package com.maakehaathkeladdu.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Snapshot of what was bought, so later price/product edits never change past orders. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private CustomerOrder order;

    @Column(nullable = false, length = 120)
    private String productName;

    @Column(nullable = false, length = 60)
    private String variantLabel;

    private int unitPrice;
    private int quantity;
    private int lineTotal;
}
