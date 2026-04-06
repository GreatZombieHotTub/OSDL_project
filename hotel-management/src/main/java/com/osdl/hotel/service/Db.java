package com.osdl.hotel.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class Db {

    private static final String JDBC_URL;

    static {
        try {
            Path dir = Path.of(System.getProperty("user.home"), "osdl-hotel-data");
            Files.createDirectories(dir);
            Path file = dir.resolve("hotel");
            String path = file.toAbsolutePath().toString().replace('\\', '/');
            JDBC_URL = "jdbc:h2:file:" + path + ";DB_CLOSE_DELAY=-1;AUTO_SERVER=TRUE";
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private Db() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(JDBC_URL, "sa", "");
    }

    public static String jdbcUrlForDisplay() {
        return JDBC_URL;
    }

    public static void initSchema() throws SQLException {
        try (Connection c = getConnection(); Statement st = c.createStatement()) {
            st.execute("""
                    CREATE TABLE IF NOT EXISTS rooms (
                      id VARCHAR(64) PRIMARY KEY,
                      number VARCHAR(32) NOT NULL,
                      type VARCHAR(32) NOT NULL,
                      nightly_rate DOUBLE NOT NULL,
                      available BOOLEAN NOT NULL
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS customers (
                      id VARCHAR(64) PRIMARY KEY,
                      full_name VARCHAR(256) NOT NULL,
                      email VARCHAR(256) NOT NULL,
                      phone VARCHAR(64)
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS bookings (
                      id VARCHAR(64) PRIMARY KEY,
                      room_id VARCHAR(64) NOT NULL,
                      customer_id VARCHAR(64) NOT NULL,
                      check_in DATE NOT NULL,
                      check_out DATE NOT NULL,
                      status VARCHAR(32) NOT NULL,
                      nightly_rate_snapshot DOUBLE NOT NULL,
                      FOREIGN KEY (room_id) REFERENCES rooms(id),
                      FOREIGN KEY (customer_id) REFERENCES customers(id)
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS bills (
                      id VARCHAR(64) PRIMARY KEY,
                      booking_id VARCHAR(64) NOT NULL,
                      customer_name VARCHAR(256) NOT NULL,
                      room_number VARCHAR(32) NOT NULL,
                      subtotal DOUBLE NOT NULL,
                      tax DOUBLE NOT NULL,
                      grand_total DOUBLE NOT NULL,
                      issued_at TIMESTAMP NOT NULL,
                      FOREIGN KEY (booking_id) REFERENCES bookings(id)
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS bill_lines (
                      bill_id VARCHAR(64) NOT NULL,
                      line_order INT NOT NULL,
                      description VARCHAR(512) NOT NULL,
                      amount DOUBLE NOT NULL,
                      PRIMARY KEY (bill_id, line_order),
                      FOREIGN KEY (bill_id) REFERENCES bills(id)
                    )""");
        }
    }
}
