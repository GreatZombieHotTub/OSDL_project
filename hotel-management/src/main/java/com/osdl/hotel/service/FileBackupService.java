package com.osdl.hotel.service;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Binary serialization backup in addition to JDBC — satisfies explicit “file handling”
 * alongside the database.
 */
public final class FileBackupService {

    private FileBackupService() {
    }

    public static void writeSnapshot(HotelSnapshot snapshot, Path file) throws IOException {
        Files.createDirectories(file.getParent());
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(file))) {
            out.writeObject(snapshot);
        }
    }

    public static HotelSnapshot readSnapshot(Path file) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
            return (HotelSnapshot) in.readObject();
        }
    }

    /** Plain text export of rooms + guests (character stream / I/O lab tie-in). */
    public static void exportDirectoryText(HotelRepository repo, Path file) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("=== ROOMS ===\n");
        for (var r : repo.getRooms()) {
            sb.append(r.getNumber()).append("\t").append(r.getType().name())
                    .append("\t").append(r.getNightlyRate()).append("\t").append(r.isAvailable()).append("\n");
        }
        sb.append("\n=== GUESTS ===\n");
        for (var c : repo.getCustomers()) {
            sb.append(c.getFullName()).append("\t").append(c.getEmail()).append("\t").append(c.getPhone()).append("\n");
        }
        Files.writeString(file, sb.toString());
    }
}
