package com.maakehaathkeladdu.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Single-row table (id = 1) holding shop-wide settings. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class ShopSettings {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id = SINGLETON_ID;

    @Column(length = 100)
    private String shopName = "Maa Ke Haath Ke Laddu";

    /** Digits only, with country code, e.g. 919876543210. */
    @Column(length = 20)
    private String whatsappNumber;

    @Column(length = 100)
    private String upiId;

    private int freeDeliveryThreshold = 999;

    private int deliveryFee = 60;

    /** BCrypt hash of the admin PIN. */
    @Column(length = 100)
    private String adminPinHash;
}
