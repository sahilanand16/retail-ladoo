package com.maakehaathkeladdu.model;

public enum OrderStatus {
    PLACED("Placed"),
    CONFIRMED("Confirmed"),
    PREPARING("Preparing"),
    OUT_FOR_DELIVERY("Out for Delivery"),
    DELIVERED("Delivered");

    private final String label;

    OrderStatus(String label) { this.label = label; }

    public String getLabel() { return label; }
}
