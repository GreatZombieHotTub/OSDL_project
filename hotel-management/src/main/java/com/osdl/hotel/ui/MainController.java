package com.osdl.hotel.ui;

import com.osdl.hotel.service.FileBackupService;
import com.osdl.hotel.service.HotelRepository;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.MenuBar;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Objects;

public class MainController {

    @FXML private MenuBar menuBar;
    @FXML private StackPane contentArea;

    @FXML private Node dashboard;
    @FXML private Node rooms;
    @FXML private Node guests;
    @FXML private Node bookings;
    @FXML private Node billing;

    @FXML private Button btnDashboard;
    @FXML private Button btnRooms;
    @FXML private Button btnGuests;
    @FXML private Button btnBookings;
    @FXML private Button btnBilling;

    private List<Node> pages;
    private List<Button> navButtons;

    @FXML
    public void initialize() {
        pages = List.of(dashboard, rooms, guests, bookings, billing);
        navButtons = List.of(btnDashboard, btnRooms, btnGuests, btnBookings, btnBilling);
    }

    private void showPage(int index) {
        for (int i = 0; i < pages.size(); i++) {
            boolean visible = i == index;
            pages.get(i).setVisible(visible);
            pages.get(i).setManaged(visible);
            navButtons.get(i).getStyleClass().removeAll("nav-btn-active", "nav-btn");
            navButtons.get(i).getStyleClass().add(visible ? "nav-btn-active" : "nav-btn");
        }
    }

    @FXML private void onShowDashboard() { showPage(0); }
    @FXML private void onShowRooms()     { showPage(1); }
    @FXML private void onShowGuests()    { showPage(2); }
    @FXML private void onShowBookings()  { showPage(3); }
    @FXML private void onShowBilling()   { showPage(4); }

    @FXML
    private void onLogout() {
        try {
            Parent root = FXMLLoader.load(Objects.requireNonNull(
                    getClass().getResource("/fxml/login.fxml")));
            Stage stage = (Stage) menuBar.getScene().getWindow();
            Scene scene = new Scene(root, 400, 600);
            stage.setScene(scene);
            stage.setTitle("OSDL Hotel — Login");
            stage.setResizable(false);
        } catch (IOException e) {
            popup(Alert.AlertType.ERROR, "Could not load login screen.");
        }
    }

    @FXML
    private void onExit() {
        Platform.exit();
    }

    @FXML
    private void onAbout() {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("About");
        a.setHeaderText("OSDL Hotel Management");
        a.setContentText("FXML views for Scene Builder. Data: H2 JDBC in ~/osdl-hotel-data. "
                + "File menu: binary snapshot (serialization) and text directory export.");
        a.showAndWait();
    }

    @FXML
    private void onSaveBinaryBackup() {
        FileChooser ch = new FileChooser();
        ch.setTitle("Save binary backup");
        ch.getExtensionFilters().add(new FileChooser.ExtensionFilter("DAT", "*.dat"));
        ch.setInitialFileName("hotel-backup.dat");
        File f = ch.showSaveDialog(window());
        if (f == null) return;
        try {
            HotelRepository.getInstance().saveBinaryBackup(f.toPath());
            popup(Alert.AlertType.INFORMATION, "Saved:\n" + f.getAbsolutePath());
        } catch (Exception ex) {
            popup(Alert.AlertType.ERROR, ex.getMessage());
        }
    }

    @FXML
    private void onRestoreBinaryBackup() {
        FileChooser ch = new FileChooser();
        ch.setTitle("Open backup");
        ch.getExtensionFilters().add(new FileChooser.ExtensionFilter("DAT", "*.dat"));
        File f = ch.showOpenDialog(window());
        if (f == null) return;
        try {
            HotelRepository.getInstance().restoreBinaryBackup(f.toPath());
            popup(Alert.AlertType.INFORMATION, "Database restored from backup.");
        } catch (Exception ex) {
            popup(Alert.AlertType.ERROR, ex.getMessage());
        }
    }

    @FXML
    private void onExportDirectoryText() {
        FileChooser ch = new FileChooser();
        ch.setTitle("Export directory");
        ch.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text", "*.txt"));
        ch.setInitialFileName("hotel-directory.txt");
        File f = ch.showSaveDialog(window());
        if (f == null) return;
        try {
            FileBackupService.exportDirectoryText(HotelRepository.getInstance(), f.toPath());
            popup(Alert.AlertType.INFORMATION, "Wrote:\n" + f.getAbsolutePath());
        } catch (Exception ex) {
            popup(Alert.AlertType.ERROR, ex.getMessage());
        }
    }

    private Window window() {
        return menuBar.getScene().getWindow();
    }

    private void popup(Alert.AlertType type, String msg) {
        Alert a = new Alert(type, msg, ButtonType.OK);
        a.showAndWait();
    }
}
