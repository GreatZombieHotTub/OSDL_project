package com.osdl.hotel.model;

public enum RoomType {
    STANDARD("Standard", 79.99),
    DELUXE("Deluxe", 129.99),
    SUITE("Suite", 219.99),
    PENTHOUSE("Penthouse", 399.99);

    private final String label;
    private final double defaultNightlyRate;

    RoomType(String label, double defaultNightlyRate) {
        this.label = label;
        this.defaultNightlyRate = defaultNightlyRate;
    }

    public String getLabel() {
        return label;
    }

    public double getDefaultNightlyRate() {
        return defaultNightlyRate;
    }

    @Override
    public String toString() {
        return label;
    }
}
