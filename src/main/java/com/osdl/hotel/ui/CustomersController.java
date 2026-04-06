package com.osdl.hotel.ui;

import com.osdl.hotel.model.Customer;
import com.osdl.hotel.service.HotelRepository;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.net.URL;
import java.util.ResourceBundle;

public class CustomersController implements Initializable {

    @FXML
    private TextField tfName;

    @FXML
    private TextField tfEmail;

    @FXML
    private TextField tfPhone;

    @FXML
    private TableView<Customer> tableCustomers;

    @FXML
    private TableColumn<Customer, String> colName;

    @FXML
    private TableColumn<Customer, String> colEmail;

    @FXML
    private TableColumn<Customer, String> colPhone;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        colEmail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        colPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        reload();
    }

    @FXML
    private void onAddCustomer() {
        String name = tfName.getText() == null ? "" : tfName.getText().trim();
        String email = tfEmail.getText() == null ? "" : tfEmail.getText().trim();
        String phone = tfPhone.getText() == null ? "" : tfPhone.getText().trim();
        if (name.isEmpty() || email.isEmpty()) {
            alert(Alert.AlertType.WARNING, "Name and email are required.");
            return;
        }
        HotelRepository.getInstance().addCustomer(name, email, phone);
        tfName.clear();
        tfEmail.clear();
        tfPhone.clear();
        reload();
    }

    @FXML
    private void onRefreshList() {
        reload();
    }

    private void reload() {
        tableCustomers.setItems(FXCollections.observableArrayList(HotelRepository.getInstance().getCustomers()));
    }

    private void alert(Alert.AlertType type, String msg) {
        Alert a = new Alert(type, msg, ButtonType.OK);
        a.showAndWait();
    }
}
