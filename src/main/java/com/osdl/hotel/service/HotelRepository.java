package com.osdl.hotel.service;

import com.osdl.hotel.model.*;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;


public final class HotelRepository {

    public static final double TAX_RATE = 0.10;

    private static final HotelRepository INSTANCE = new HotelRepository();

    // ReadWriteLock: multiple threads can read simultaneously,
    // but write operations get exclusive access.
    private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();

    private HotelRepository() {
    }

    public static HotelRepository getInstance() {
        return INSTANCE;
    }

    public void init() {
        try {
            Class.forName("org.h2.Driver");
            Db.initSchema();
            if (countRooms() == 0) {
                seedSampleData();
            }
        } catch (Exception e) {
            throw new RuntimeException("Database init failed", e);
        }
    }

    private int countRooms() throws SQLException {
        try (Connection c = Db.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM rooms")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    // seedSampleData calls addRoom/addCustomer which acquire the write lock.
    // ReentrantReadWriteLock supports reentrance so this is safe.
    private void seedSampleData() throws SQLException {
        addRoom("101", RoomType.STANDARD, RoomType.STANDARD.getDefaultNightlyRate());
        addRoom("102", RoomType.STANDARD, RoomType.STANDARD.getDefaultNightlyRate());
        addRoom("201", RoomType.DELUXE, RoomType.DELUXE.getDefaultNightlyRate());
        addRoom("202", RoomType.DELUXE, RoomType.DELUXE.getDefaultNightlyRate());
        addRoom("301", RoomType.SUITE, RoomType.SUITE.getDefaultNightlyRate());
        addRoom("PH1", RoomType.PENTHOUSE, RoomType.PENTHOUSE.getDefaultNightlyRate());
        addCustomer("Alex Kim", "alex@example.com", "555-0101");
        addCustomer("Sam Rivera", "sam@example.com", "555-0102");
    }

    public Path getJdbcDataDirectory() {
        return Path.of(System.getProperty("user.home"), "osdl-hotel-data");
    }

    public String getJdbcUrlDescription() {
        return Db.jdbcUrlForDisplay();
    }

    // ----------------------------------------------------------------
    // READ operations — shared read lock, concurrent reads allowed
    // ----------------------------------------------------------------

    public List<Room> getRooms() {
        rwLock.readLock().lock();
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, number, type, nightly_rate, available FROM rooms ORDER BY number")) {
            return mapRooms(ps.executeQuery());
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    private List<Room> mapRooms(ResultSet rs) throws SQLException {
        List<Room> list = new ArrayList<>();
        while (rs.next()) {
            list.add(new Room(rs.getString("id"), rs.getString("number"),
                    RoomType.valueOf(rs.getString("type")), rs.getDouble("nightly_rate"), rs.getBoolean("available")));
        }
        return list;
    }

    public List<Customer> getCustomers() {
        rwLock.readLock().lock();
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, full_name, email, phone FROM customers ORDER BY full_name")) {
            return mapCustomers(ps.executeQuery());
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    private List<Customer> mapCustomers(ResultSet rs) throws SQLException {
        List<Customer> list = new ArrayList<>();
        while (rs.next()) {
            list.add(new Customer(rs.getString("id"), rs.getString("full_name"),
                    rs.getString("email"), rs.getString("phone")));
        }
        return list;
    }

    public List<Booking> getBookings() {
        rwLock.readLock().lock();
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, room_id, customer_id, check_in, check_out, status, nightly_rate_snapshot FROM bookings ORDER BY check_in DESC")) {
            return mapBookings(ps.executeQuery());
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    private List<Booking> mapBookings(ResultSet rs) throws SQLException {
        List<Booking> list = new ArrayList<>();
        while (rs.next()) {
            list.add(new Booking(rs.getString("id"), rs.getString("room_id"), rs.getString("customer_id"),
                    rs.getDate("check_in").toLocalDate(), rs.getDate("check_out").toLocalDate(),
                    BookingStatus.valueOf(rs.getString("status")), rs.getDouble("nightly_rate_snapshot")));
        }
        return list;
    }

    public List<Bill> getBills() {
        rwLock.readLock().lock();
        try (Connection c = Db.getConnection()) {
            Map<String, List<BillLine>> linesByBill = new HashMap<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT bill_id, description, amount FROM bill_lines ORDER BY bill_id, line_order");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String bid = rs.getString("bill_id");
                    linesByBill.computeIfAbsent(bid, k -> new ArrayList<>())
                            .add(new BillLine(rs.getString("description"), rs.getDouble("amount")));
                }
            }
            List<Bill> bills = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT id, booking_id, customer_name, room_number, subtotal, tax, grand_total, issued_at FROM bills ORDER BY issued_at DESC");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String billId = rs.getString("id");
                    List<BillLine> lines = linesByBill.getOrDefault(billId, List.of());
                    Timestamp ts = rs.getTimestamp("issued_at");
                    bills.add(Bill.fromStored(billId, rs.getString("booking_id"), rs.getString("customer_name"),
                            rs.getString("room_number"), lines, rs.getDouble("subtotal"),
                            rs.getDouble("tax"), rs.getDouble("grand_total"), ts.toLocalDateTime()));
                }
            }
            return bills;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    // ----------------------------------------------------------------
    // WRITE operations — exclusive write lock, blocks all reads/writes
    // ----------------------------------------------------------------

    public void addRoom(String number, RoomType type, double nightlyRate) {
        String id = uuid();
        rwLock.writeLock().lock();
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO rooms (id, number, type, nightly_rate, available) VALUES (?,?,?,?,TRUE)")) {
            ps.setString(1, id);
            ps.setString(2, number);
            ps.setString(3, type.name());
            ps.setDouble(4, nightlyRate);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public void addCustomer(String fullName, String email, String phone) {
        String id = uuid();
        rwLock.writeLock().lock();
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO customers (id, full_name, email, phone) VALUES (?,?,?,?)")) {
            ps.setString(1, id);
            ps.setString(2, fullName);
            ps.setString(3, email);
            ps.setString(4, phone == null ? "" : phone);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    // findRoomById/findCustomerById/findBookingById delegate to the
    // locked getRooms/getCustomers/getBookings above — no extra locking needed.

    public Optional<Room> findRoomById(String id) {
        return getRooms().stream().filter(r -> r.getId().equals(id)).findFirst();
    }

    public Optional<Booking> findBookingById(String id) {
        return getBookings().stream().filter(b -> b.getId().equals(id)).findFirst();
    }

    public Optional<Customer> findCustomerById(String id) {
        return getCustomers().stream().filter(c -> c.getId().equals(id)).findFirst();
    }

    public List<Room> filterRooms(RoomType typeOrAll, Boolean availableOrAll) {
        return getRooms().stream()
                .filter(r -> typeOrAll == null || r.getType() == typeOrAll)
                .filter(r -> availableOrAll == null || r.isAvailable() == availableOrAll)
                .collect(Collectors.toList());
    }

    // createBooking: write lock prevents two threads from booking the
    // same room at the same time (both passing the availability check
    // before either commits the UPDATE).
    public Booking createBooking(String roomId, String customerId, LocalDate checkIn, LocalDate checkOut) {
        Objects.requireNonNull(checkIn);
        Objects.requireNonNull(checkOut);
        if (!checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("Check-out must be after check-in");
        }
        rwLock.writeLock().lock();
        try (Connection c = Db.getConnection()) {
            c.setAutoCommit(false);
            try {
                Room room = findRoomByIdTx(c, roomId).orElseThrow(() -> new IllegalArgumentException("Room not found"));
                if (!room.isAvailable()) {
                    throw new IllegalStateException("Room is not available");
                }
                validateCustomerTx(c, customerId);

                String bid = uuid();
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO bookings (id, room_id, customer_id, check_in, check_out, status, nightly_rate_snapshot) VALUES (?,?,?,?,?,?,?)")) {
                    ps.setString(1, bid);
                    ps.setString(2, roomId);
                    ps.setString(3, customerId);
                    ps.setDate(4, Date.valueOf(checkIn));
                    ps.setDate(5, Date.valueOf(checkOut));
                    ps.setString(6, BookingStatus.ACTIVE.name());
                    ps.setDouble(7, room.getNightlyRate());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE rooms SET available = FALSE WHERE id = ?")) {
                    ps.setString(1, roomId);
                    ps.executeUpdate();
                }
                c.commit();
                return new Booking(bid, roomId, customerId, checkIn, checkOut, BookingStatus.ACTIVE, room.getNightlyRate());
            } catch (Exception e) {
                c.rollback();
                if (e instanceof RuntimeException re) {
                    throw re;
                }
                throw new RuntimeException(e);
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    private Optional<Room> findRoomByIdTx(Connection c, String id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, number, type, nightly_rate, available FROM rooms WHERE id = ?")) {
            ps.setString(1, id);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                return Optional.empty();
            }
            return Optional.of(new Room(rs.getString("id"), rs.getString("number"),
                    RoomType.valueOf(rs.getString("type")), rs.getDouble("nightly_rate"), rs.getBoolean("available")));
        }
    }

    private void validateCustomerTx(Connection c, String id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM customers WHERE id = ?")) {
            ps.setString(1, id);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                throw new IllegalArgumentException("Customer not found");
            }
        }
    }

    // checkout: write lock prevents checking out the same booking twice
    // or interleaving with a new booking for the same room.
    public Bill checkout(String bookingId) {
        rwLock.writeLock().lock();
        try (Connection c = Db.getConnection()) {
            c.setAutoCommit(false);
            try {
                Booking booking = findBookingByIdTx(c, bookingId).orElseThrow(() -> new IllegalArgumentException("Booking not found"));
                if (booking.getStatus() != BookingStatus.ACTIVE) {
                    throw new IllegalStateException("Booking is not active");
                }
                Room room = findRoomByIdTx(c, booking.getRoomId()).orElseThrow();
                Customer customer = findCustomerByIdTx(c, booking.getCustomerId()).orElseThrow();

                long nights = java.time.temporal.ChronoUnit.DAYS.between(booking.getCheckIn(), booking.getCheckOut());
                if (nights < 1) {
                    nights = 1;
                }
                double roomTotal = nights * booking.getNightlyRateSnapshot();
                List<BillLine> lines = new ArrayList<>();
                lines.add(new BillLine("Room (" + nights + " nights @ " + String.format("%.2f", booking.getNightlyRateSnapshot()) + ")", roomTotal));
                lines.add(new BillLine("Service fee", 12.50));

                Bill bill = Bill.createAtCheckout(uuid(), booking.getId(), customer.getFullName(), room.getNumber(), lines, TAX_RATE);
                insertBill(c, bill);
                try (PreparedStatement ps = c.prepareStatement("UPDATE bookings SET status = ? WHERE id = ?")) {
                    ps.setString(1, BookingStatus.CHECKED_OUT.name());
                    ps.setString(2, bookingId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE rooms SET available = TRUE WHERE id = ?")) {
                    ps.setString(1, room.getId());
                    ps.executeUpdate();
                }
                c.commit();
                return bill;
            } catch (Exception e) {
                c.rollback();
                if (e instanceof RuntimeException re) {
                    throw re;
                }
                throw new RuntimeException(e);
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    private Optional<Booking> findBookingByIdTx(Connection c, String id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, room_id, customer_id, check_in, check_out, status, nightly_rate_snapshot FROM bookings WHERE id = ?")) {
            ps.setString(1, id);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                return Optional.empty();
            }
            return Optional.of(new Booking(rs.getString("id"), rs.getString("room_id"), rs.getString("customer_id"),
                    rs.getDate("check_in").toLocalDate(), rs.getDate("check_out").toLocalDate(),
                    BookingStatus.valueOf(rs.getString("status")), rs.getDouble("nightly_rate_snapshot")));
        }
    }

    private Optional<Customer> findCustomerByIdTx(Connection c, String id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id, full_name, email, phone FROM customers WHERE id = ?")) {
            ps.setString(1, id);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                return Optional.empty();
            }
            return Optional.of(new Customer(rs.getString("id"), rs.getString("full_name"),
                    rs.getString("email"), rs.getString("phone")));
        }
    }

    private void insertBill(Connection c, Bill bill) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO bills (id, booking_id, customer_name, room_number, subtotal, tax, grand_total, issued_at) VALUES (?,?,?,?,?,?,?,?)")) {
            ps.setString(1, bill.getId());
            ps.setString(2, bill.getBookingId());
            ps.setString(3, bill.getCustomerName());
            ps.setString(4, bill.getRoomNumber());
            ps.setDouble(5, bill.getSubtotal());
            ps.setDouble(6, bill.getTax());
            ps.setDouble(7, bill.getGrandTotal());
            ps.setTimestamp(8, Timestamp.valueOf(bill.getIssuedAt()));
            ps.executeUpdate();
        }
        int order = 0;
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO bill_lines (bill_id, line_order, description, amount) VALUES (?,?,?,?)")) {
            for (BillLine line : bill.getLines()) {
                ps.setString(1, bill.getId());
                ps.setInt(2, order++);
                ps.setString(3, line.getDescription());
                ps.setDouble(4, line.getAmount());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public HotelSnapshot buildSnapshot() {
        HotelSnapshot s = new HotelSnapshot();
        s.getRooms().addAll(getRooms());
        s.getCustomers().addAll(getCustomers());
        s.getBookings().addAll(getBookings());
        s.getBills().addAll(getBills());
        return s;
    }

    // replaceFromSnapshot: write lock ensures no reads or other writes
    // can interleave while the entire database is being replaced.
    public void replaceFromSnapshot(HotelSnapshot snap) throws SQLException {
        rwLock.writeLock().lock();
        try (Connection c = Db.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (Statement st = c.createStatement()) {
                    st.execute("DELETE FROM bill_lines");
                    st.execute("DELETE FROM bills");
                    st.execute("DELETE FROM bookings");
                    st.execute("DELETE FROM customers");
                    st.execute("DELETE FROM rooms");
                }
                for (Room r : snap.getRooms()) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO rooms (id, number, type, nightly_rate, available) VALUES (?,?,?,?,?)")) {
                        ps.setString(1, r.getId());
                        ps.setString(2, r.getNumber());
                        ps.setString(3, r.getType().name());
                        ps.setDouble(4, r.getNightlyRate());
                        ps.setBoolean(5, r.isAvailable());
                        ps.executeUpdate();
                    }
                }
                for (Customer g : snap.getCustomers()) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO customers (id, full_name, email, phone) VALUES (?,?,?,?)")) {
                        ps.setString(1, g.getId());
                        ps.setString(2, g.getFullName());
                        ps.setString(3, g.getEmail());
                        ps.setString(4, g.getPhone());
                        ps.executeUpdate();
                    }
                }
                for (Booking b : snap.getBookings()) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO bookings (id, room_id, customer_id, check_in, check_out, status, nightly_rate_snapshot) VALUES (?,?,?,?,?,?,?)")) {
                        ps.setString(1, b.getId());
                        ps.setString(2, b.getRoomId());
                        ps.setString(3, b.getCustomerId());
                        ps.setDate(4, Date.valueOf(b.getCheckIn()));
                        ps.setDate(5, Date.valueOf(b.getCheckOut()));
                        ps.setString(6, b.getStatus().name());
                        ps.setDouble(7, b.getNightlyRateSnapshot());
                        ps.executeUpdate();
                    }
                }
                for (Bill bill : snap.getBills()) {
                    insertBill(c, bill);
                }
                c.commit();
            } catch (Exception e) {
                c.rollback();
                if (e instanceof SQLException se) {
                    throw se;
                }
                throw new SQLException(e);
            } finally {
                c.setAutoCommit(true);
            }
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public void saveBinaryBackup(java.nio.file.Path file) throws java.io.IOException {
        FileBackupService.writeSnapshot(buildSnapshot(), file);
    }

    public void restoreBinaryBackup(java.nio.file.Path file) throws Exception {
        HotelSnapshot snap = FileBackupService.readSnapshot(file);
        replaceFromSnapshot(snap);
    }

    private static String uuid() {
        return UUID.randomUUID().toString();
    }
}
