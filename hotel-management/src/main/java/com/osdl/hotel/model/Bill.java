package com.osdl.hotel.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Bill implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String bookingId;
    private final String customerName;
    private final String roomNumber;
    private final List<BillLine> lines;
    private final double subtotal;
    private final double tax;
    private final double grandTotal;
    private final LocalDateTime issuedAt;

    private Bill(String id, String bookingId, String customerName, String roomNumber, List<BillLine> lines,
                 double subtotal, double tax, double grandTotal, LocalDateTime issuedAt) {
        this.id = id;
        this.bookingId = bookingId;
        this.customerName = customerName;
        this.roomNumber = roomNumber;
        this.lines = new ArrayList<>(lines);
        this.subtotal = subtotal;
        this.tax = tax;
        this.grandTotal = grandTotal;
        this.issuedAt = issuedAt;
    }

    /** New bill at checkout: tax computed from line subtotal. */
    public static Bill createAtCheckout(String id, String bookingId, String customerName, String roomNumber,
                                        List<BillLine> lines, double taxRate) {
        double sub = 0;
        for (BillLine line : lines) {
            sub += line.getAmount();
        }
        double subtotal = round2(sub);
        double tax = round2(sub * taxRate);
        double grand = round2(subtotal + tax);
        return new Bill(id, bookingId, customerName, roomNumber, lines, subtotal, tax, grand, LocalDateTime.now());
    }

    /** Loaded from JDBC / binary snapshot (amounts already finalized). */
    public static Bill fromStored(String id, String bookingId, String customerName, String roomNumber,
                                  List<BillLine> lines, double subtotal, double tax, double grandTotal,
                                  LocalDateTime issuedAt) {
        return new Bill(id, bookingId, customerName, roomNumber, lines, subtotal, tax, grandTotal, issuedAt);
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    public String getId() {
        return id;
    }

    public String getBookingId() {
        return bookingId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public List<BillLine> getLines() {
        return Collections.unmodifiableList(lines);
    }

    public double getSubtotal() {
        return subtotal;
    }

    public double getTax() {
        return tax;
    }

    public double getGrandTotal() {
        return grandTotal;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }
}
