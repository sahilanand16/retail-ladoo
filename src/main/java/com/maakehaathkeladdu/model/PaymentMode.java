package com.maakehaathkeladdu.model;

public enum PaymentMode {
    UPI("UPI"),
    COD("Cash on Delivery");

    private final String label;

    PaymentMode(String label) { this.label = label; }

    public String getLabel() { return label; }
}
