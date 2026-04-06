package com.osdl.hotel.model;

import java.io.Serializable;

public class Room implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String number;
    private RoomType type;
    private double nightlyRate;
    private boolean available;

    public Room(String id, String number, RoomType type, double nightlyRate, boolean available) {
        this.id = id;
        this.number = number;
        this.type = type;
        this.nightlyRate = nightlyRate;
        this.available = available;
    }

    public String getId() {
        return id;
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public RoomType getType() {
        return type;
    }

    public void setType(RoomType type) {
        this.type = type;
    }

    public double getNightlyRate() {
        return nightlyRate;
    }

    public void setNightlyRate(double nightlyRate) {
        this.nightlyRate = nightlyRate;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
