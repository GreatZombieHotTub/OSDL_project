package com.osdl.hotel.model;

import java.io.Serializable;

public class BillLine implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String description;
    private final double amount;

    public BillLine(String description, double amount) {
        this.description = description;
        this.amount = amount;
    }

    public String getDescription() {
        return description;
    }

    public double getAmount() {
        return amount;
    }
}
