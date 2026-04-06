package com.osdl.hotel.ui;

import java.net.URL;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

import com.osdl.hotel.model.Bill;
import com.osdl.hotel.model.BookingStatus;
import com.osdl.hotel.service.HotelRepository;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;

public class DashboardController implements Initializable {

    @FXML
    private Label lblRooms;

    @FXML
    private Label lblAvailable;

    @FXML
    private Label lblBookingsActive;

    @FXML
    private Label lblRevenue;

    @FXML
    private ListView<String> listSnapshot;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        refresh();
    }

    @FXML
    private void onRefresh() {
        refresh();
    }

    private void refresh() {
        HotelRepository repo = HotelRepository.getInstance();
        var rooms = repo.getRooms();
        long avail = rooms.stream().filter(r -> r.isAvailable()).count();
        long activeBookings = repo.getBookings().stream()
                .filter(b -> b.getStatus() == BookingStatus.ACTIVE)
                .count();
        double revenue = repo.getBills().stream().mapToDouble(Bill::getGrandTotal).sum();

        lblRooms.setText(String.valueOf(rooms.size()));
        lblAvailable.setText(String.valueOf(avail));
        lblBookingsActive.setText(String.valueOf(activeBookings));
        lblRevenue.setText(String.format("Rs %.2f", revenue));

        var lines = repo.getBookings().stream()
                .sorted((a, b) -> b.getCheckIn().compareTo(a.getCheckIn()))
                .limit(12)
                .map(b -> {
                    var room = repo.findRoomById(b.getRoomId()).map(r -> r.getNumber()).orElse("?");
                    var cust = repo.findCustomerById(b.getCustomerId()).map(c -> c.getFullName()).orElse("?");
                    return b.getStatus() + " · Room " + room + " · " + cust + " · " + b.getCheckIn();
                })
                .collect(Collectors.toList());
        listSnapshot.setItems(FXCollections.observableArrayList(lines));
    }
}
