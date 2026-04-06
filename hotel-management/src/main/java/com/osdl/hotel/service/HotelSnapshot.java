package com.osdl.hotel.service;

import com.osdl.hotel.model.Bill;
import com.osdl.hotel.model.Booking;
import com.osdl.hotel.model.Customer;
import com.osdl.hotel.model.Room;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Serializable snapshot for ObjectOutputStream file backup (Week 6 style). */
public final class HotelSnapshot implements Serializable {
    private static final long serialVersionUID = 1L;

    private final List<Room> rooms = new ArrayList<>();
    private final List<Customer> customers = new ArrayList<>();
    private final List<Booking> bookings = new ArrayList<>();
    private final List<Bill> bills = new ArrayList<>();

    public List<Room> getRooms() {
        return rooms;
    }

    public List<Customer> getCustomers() {
        return customers;
    }

    public List<Booking> getBookings() {
        return bookings;
    }

    public List<Bill> getBills() {
        return bills;
    }
}
