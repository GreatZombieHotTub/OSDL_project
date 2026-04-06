package com.osdl.hotel.ui;

import com.osdl.hotel.model.Room;
import com.osdl.hotel.model.RoomType;
import com.osdl.hotel.service.HotelRepository;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import java.net.URL;
import java.util.ResourceBundle;

public class RoomsController implements Initializable {

    @FXML
    private TextField tfNumber;

    @FXML
    private ComboBox<RoomType> cbType;

    @FXML
    private Spinner<Double> spRate;

    @FXML
    private ComboBox<RoomType> cbFilterType;

    @FXML
    private ComboBox<String> cbFilterAvail;

    @FXML
    private TableView<Room> tableRooms;

    @FXML
    private TableColumn<Room, String> colNumber;

    @FXML
    private TableColumn<Room, String> colType;

    @FXML
    private TableColumn<Room, String> colRate;

    @FXML
    private TableColumn<Room, String> colAvail;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        cbType.setItems(FXCollections.observableArrayList(RoomType.values()));
        cbType.getSelectionModel().selectFirst();

        var filterTypes = FXCollections.<RoomType>observableArrayList();
        filterTypes.add(null);
        filterTypes.addAll(RoomType.values());
        cbFilterType.setItems(filterTypes);
        cbFilterType.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(RoomType item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "All types" : item.getLabel());
            }
        });
        cbFilterType.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(RoomType item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "All types" : item.getLabel());
            }
        });
        cbFilterType.getSelectionModel().select(0);

        cbFilterAvail.setItems(FXCollections.observableArrayList("Any", "Available only", "Occupied only"));
        cbFilterAvail.getSelectionModel().selectFirst();

        SpinnerValueFactory.DoubleSpinnerValueFactory rateFac =
                new SpinnerValueFactory.DoubleSpinnerValueFactory(1.0, 9999.0, RoomType.STANDARD.getDefaultNightlyRate(), 5.0);
        spRate.setValueFactory(rateFac);

        cbType.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null) {
                spRate.getValueFactory().setValue(b.getDefaultNightlyRate());
            }
        });

        colNumber.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNumber()));
        colType.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getType().getLabel()));
        colRate.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f", c.getValue().getNightlyRate())));
        colAvail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isAvailable() ? "Yes" : "No"));

        applyFilter();
    }

    @FXML
    private void onAddRoom() {
        String num = tfNumber.getText() == null ? "" : tfNumber.getText().trim();
        if (num.isEmpty()) {
            alert(Alert.AlertType.WARNING, "Enter a room number.");
            return;
        }
        RoomType type = cbType.getValue();
        if (type == null) {
            alert(Alert.AlertType.WARNING, "Select a room type.");
            return;
        }
        double rate = spRate.getValue();
        HotelRepository.getInstance().addRoom(num, type, rate);
        tfNumber.clear();
        applyFilter();
    }

    @FXML
    private void onApplyFilter() {
        applyFilter();
    }

    private void applyFilter() {
        RoomType t = cbFilterType.getSelectionModel().getSelectedItem();
        String av = cbFilterAvail.getSelectionModel().getSelectedItem();
        Boolean avail = null;
        if ("Available only".equals(av)) {
            avail = true;
        } else if ("Occupied only".equals(av)) {
            avail = false;
        }
        var list = HotelRepository.getInstance().filterRooms(t, avail);
        tableRooms.setItems(FXCollections.observableArrayList(list));
    }

    private void alert(Alert.AlertType type, String msg) {
        Alert a = new Alert(type, msg, ButtonType.OK);
        a.showAndWait();
    }
}
