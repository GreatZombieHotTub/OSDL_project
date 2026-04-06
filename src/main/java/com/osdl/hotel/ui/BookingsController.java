package com.osdl.hotel.ui;

import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

import com.osdl.hotel.model.Booking;
import com.osdl.hotel.model.BookingStatus;
import com.osdl.hotel.model.Customer;
import com.osdl.hotel.model.Room;
import com.osdl.hotel.service.HotelRepository;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.util.StringConverter;

public class BookingsController implements Initializable {

    @FXML
    private ComboBox<Room> cbRoom;

    @FXML
    private ComboBox<Customer> cbCustomer;

    @FXML
    private DatePicker dpCheckIn;

    @FXML
    private DatePicker dpCheckOut;

    @FXML
    private TableView<Booking> tableBookings;

    @FXML
    private TableColumn<Booking, String> colRoom;

    @FXML
    private TableColumn<Booking, String> colGuest;

    @FXML
    private TableColumn<Booking, String> colIn;

    @FXML
    private TableColumn<Booking, String> colOut;

    @FXML
    private TableColumn<Booking, String> colStatus;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        StringConverter<Room> roomConv = new StringConverter<>() {
            @Override
            public String toString(Room r) {
                return r == null ? "" : r.getNumber() + " (" + r.getType().getLabel() + ") — Rs " + String.format("%.0f", r.getNightlyRate());
            }

            @Override
            public Room fromString(String s) {
                return null;
            }
        };
        cbRoom.setConverter(roomConv);

        StringConverter<Customer> custConv = new StringConverter<>() {
            @Override
            public String toString(Customer c) {
                return c == null ? "" : c.getFullName() + " — " + c.getEmail();
            }

            @Override
            public Customer fromString(String s) {
                return null;
            }
        };
        cbCustomer.setConverter(custConv);

        colRoom.setCellValueFactory(c -> {
            Room r = HotelRepository.getInstance().findRoomById(c.getValue().getRoomId()).orElse(null);
            return new SimpleStringProperty(r == null ? "?" : r.getNumber());
        });
        colGuest.setCellValueFactory(c -> {
            Customer g = HotelRepository.getInstance().findCustomerById(c.getValue().getCustomerId()).orElse(null);
            return new SimpleStringProperty(g == null ? "?" : g.getFullName());
        });
        colIn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCheckIn().toString()));
        colOut.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCheckOut().toString()));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().name()));

        dpCheckIn.setValue(LocalDate.now());
        dpCheckOut.setValue(LocalDate.now().plusDays(2));

        // Force dark theme on table rows
        tableBookings.setStyle("-fx-background-color: #241830;");
        tableBookings.setRowFactory(tv -> {
            TableRow<Booking> row = new TableRow<>() {
                @Override
                protected void updateItem(Booking item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setStyle("-fx-background-color: #241830;");
                    } else if (isSelected()) {
                        setStyle("-fx-background-color: #7c3aed; -fx-text-fill: white;");
                    } else if (getIndex() % 2 == 0) {
                        setStyle("-fx-background-color: #241830; -fx-text-fill: #efe7fb;");
                    } else {
                        setStyle("-fx-background-color: #2a1d38; -fx-text-fill: #efe7fb;");
                    }
                }
            };
            row.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                if (isNowSelected) {
                    row.setStyle("-fx-background-color: #7c3aed; -fx-text-fill: white;");
                } else if (row.getIndex() % 2 == 0) {
                    row.setStyle("-fx-background-color: #241830; -fx-text-fill: #efe7fb;");
                } else {
                    row.setStyle("-fx-background-color: #2a1d38; -fx-text-fill: #efe7fb;");
                }
            });
            return row;
        });

        refreshRoomCombo();
        refreshCustomerCombo();
        reloadTable();
    }

    private void refreshRoomCombo() {
        var available = HotelRepository.getInstance().getRooms().stream()
                .filter(Room::isAvailable)
                .collect(Collectors.toList());
        cbRoom.setItems(FXCollections.observableArrayList(available));
        if (!available.isEmpty()) {
            cbRoom.getSelectionModel().selectFirst();
        }
    }

    private void refreshCustomerCombo() {
        cbCustomer.setItems(FXCollections.observableArrayList(HotelRepository.getInstance().getCustomers()));
        if (!cbCustomer.getItems().isEmpty()) {
            cbCustomer.getSelectionModel().selectFirst();
        }
    }

    @FXML
    private void onCreateBooking() {
        Room room = cbRoom.getSelectionModel().getSelectedItem();
        Customer cust = cbCustomer.getSelectionModel().getSelectedItem();
        LocalDate in = dpCheckIn.getValue();
        LocalDate out = dpCheckOut.getValue();
        if (room == null || cust == null || in == null || out == null) {
            alert(Alert.AlertType.WARNING, "Select room, guest, and dates.");
            return;
        }
        try {
            HotelRepository.getInstance().createBooking(room.getId(), cust.getId(), in, out);
            refreshRoomCombo();
            reloadTable();
        } catch (Exception ex) {
            alert(Alert.AlertType.ERROR, ex.getMessage());
        }
    }

    @FXML
    private void onCheckoutSelected() {
        Booking b = tableBookings.getSelectionModel().getSelectedItem();
        if (b == null) {
            alert(Alert.AlertType.INFORMATION, "Select an active booking row.");
            return;
        }
        if (b.getStatus() != BookingStatus.ACTIVE) {
            alert(Alert.AlertType.WARNING, "Only active bookings can be checked out.");
            return;
        }
        try {
            BillDialog.show(HotelRepository.getInstance().checkout(b.getId()));
            refreshRoomCombo();
            reloadTable();
        } catch (Exception ex) {
            alert(Alert.AlertType.ERROR, ex.getMessage());
        }
    }

    @FXML
    private void onReload() {
        refreshRoomCombo();
        refreshCustomerCombo();
        reloadTable();
    }

    private void reloadTable() {
        tableBookings.setItems(FXCollections.observableArrayList(HotelRepository.getInstance().getBookings()));
    }

    private void alert(Alert.AlertType type, String msg) {
        Alert a = new Alert(type, msg, ButtonType.OK);
        a.showAndWait();
    }
}