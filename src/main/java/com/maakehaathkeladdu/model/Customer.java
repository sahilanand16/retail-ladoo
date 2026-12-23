package com.maakehaathkeladdu.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Customer profile, built up automatically from orders (keyed by mobile number). */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 10)
    private String phone;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(length = 500)
    private String address;

    private int totalOrders;

    private long totalSpend;

    private Instant firstOrderAt;

    private Instant lastOrderAt;
}
