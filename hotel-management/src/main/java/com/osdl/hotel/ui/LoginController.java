package com.osdl.hotel.ui;

import com.osdl.hotel.service.Db;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;

public class LoginController {

    @FXML private TextField tfUsername;
    @FXML private PasswordField pfPassword;
    @FXML private Label lblError;

    @FXML private VBox registerPane;
    @FXML private TextField tfNewUsername;
    @FXML private PasswordField pfNewPassword;
    @FXML private PasswordField pfConfirmPassword;

    @FXML
    public void initialize() {
        ensureUsersTable();
        ensureDefaultAdmin();
    }

    private void ensureUsersTable() {
        try (Connection c = Db.getConnection();
             var st = c.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS staff_users (
                  username VARCHAR(64) PRIMARY KEY,
                  password VARCHAR(64) NOT NULL
                )""");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void ensureDefaultAdmin() {
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT COUNT(*) FROM staff_users WHERE username = 'admin'");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            if (rs.getInt(1) == 0) {
                try (PreparedStatement ins = c.prepareStatement(
                        "INSERT INTO staff_users (username, password) VALUES ('admin', 'hotel123')")) {
                    ins.executeUpdate();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onLogin() {
        String username = tfUsername.getText().trim();
        String password = pfPassword.getText().trim();

        if (username.isEmpty() || password.isEmpty()) {
            showError("Please enter username and password.");
            return;
        }

        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT 1 FROM staff_users WHERE username = ? AND password = ?")) {
            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                loadMainApp();
            } else {
                showError("Invalid username or password.");
                pfPassword.clear();
            }
        } catch (SQLException e) {
            showError("Database error: " + e.getMessage());
        }
    }

    @FXML
    private void onShowRegister() {
        registerPane.setVisible(true);
        registerPane.setManaged(true);
        lblError.setText("");
    }

    @FXML
    private void onHideRegister() {
        registerPane.setVisible(false);
        registerPane.setManaged(false);
        tfNewUsername.clear();
        pfNewPassword.clear();
        pfConfirmPassword.clear();
        lblError.setText("");
    }

    @FXML
    private void onRegister() {
        String newUsername = tfNewUsername.getText().trim();
        String newPassword = pfNewPassword.getText().trim();
        String confirmPassword = pfConfirmPassword.getText().trim();

        if (newUsername.isEmpty() || newPassword.isEmpty()) {
            showError("Username and password cannot be empty.");
            return;
        }
        if (!newPassword.equals(confirmPassword)) {
            showError("Passwords do not match.");
            return;
        }
        if (newPassword.length() < 6) {
            showError("Password must be at least 6 characters.");
            return;
        }

        try (Connection c = Db.getConnection()) {
            // Check if username already exists
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT 1 FROM staff_users WHERE username = ?")) {
                ps.setString(1, newUsername);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    showError("Username already exists.");
                    return;
                }
            }
            // Insert new user
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO staff_users (username, password) VALUES (?, ?)")) {
                ps.setString(1, newUsername);
                ps.setString(2, newPassword);
                ps.executeUpdate();
            }
            lblError.setStyle("-fx-text-fill: #2ecc71;");
            lblError.setText("Account created! You can now login.");
            onHideRegister();
        } catch (SQLException e) {
            showError("Error creating account: " + e.getMessage());
        }
    }

    private void loadMainApp() {
        try {
            Parent root = FXMLLoader.load(Objects.requireNonNull(
                    getClass().getResource("/fxml/main.fxml")));
            Stage stage = (Stage) tfUsername.getScene().getWindow();
            Scene scene = new Scene(root, 1100, 720);
            stage.setScene(scene);
            stage.setTitle("OSDL Hotel — Scene Builder + JDBC + file backup");
            stage.setMinWidth(900);
            stage.setMinHeight(600);
            stage.setResizable(true);
        } catch (IOException e) {
            showError("Failed to load application.");
        }
    }

    private void showError(String msg) {
        lblError.setStyle("-fx-text-fill: #e74c3c;");
        lblError.setText(msg);
    }
}
