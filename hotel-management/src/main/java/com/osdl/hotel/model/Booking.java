package com.osdl.hotel.model;

import java.io.Serializable;
import java.time.LocalDate;

public class Booking implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String roomId;
    private final String customerId;
    private final LocalDate checkIn;
    private final LocalDate checkOut;
    private BookingStatus status;
    private final double nightlyRateSnapshot;

    public Booking(String id, String roomId, String customerId, LocalDate checkIn, LocalDate checkOut,
                   BookingStatus status, double nightlyRateSnapshot) {
        this.id = id;
        this.roomId = roomId;
        this.customerId = customerId;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.status = status;
        this.nightlyRateSnapshot = nightlyRateSnapshot;
    }

    public String getId() {
        return id;
    }

    public String getRoomId() {
        return roomId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public LocalDate getCheckIn() {
        return checkIn;
    }

    public LocalDate getCheckOut() {
        return checkOut;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public double getNightlyRateSnapshot() {
        return nightlyRateSnapshot;
    }
}
