package com.osdl.hotel.ui;

import com.osdl.hotel.model.Bill;
import com.osdl.hotel.model.BillLine;
import com.osdl.hotel.service.HotelRepository;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.FileChooser;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.format.DateTimeFormatter;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class BillingController implements Initializable {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // Extra charges stored per bill in memory (added on top of existing bill)
    private final java.util.Map<String, List<BillLine>> extraCharges = new java.util.HashMap<>();

    @FXML private TableView<Bill> tableBills;
    @FXML private TableColumn<Bill, String> colBillId;
    @FXML private TableColumn<Bill, String> colGuest;
    @FXML private TableColumn<Bill, String> colRoom;
    @FXML private TableColumn<Bill, String> colTotal;
    @FXML private TableColumn<Bill, String> colIssued;
    @FXML private TextArea txtDetail;
    @FXML private Label lblDataPath;
    @FXML private ComboBox<String> cbExtraService;
    @FXML private TextField tfExtraAmount;
    @FXML private Label lblChargeMsg;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colBillId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getId()));
        colGuest.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCustomerName()));
        colRoom.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRoomNumber()));
        colTotal.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f", c.getValue().getGrandTotal())));
        colIssued.setCellValueFactory(c -> new SimpleStringProperty(FMT.format(c.getValue().getIssuedAt())));

        lblDataPath.setText(HotelRepository.getInstance().getJdbcDataDirectory().toAbsolutePath()
                + " — " + HotelRepository.getInstance().getJdbcUrlDescription());

        // Extra services dropdown
        cbExtraService.setItems(FXCollections.observableArrayList(
                "Extra Bed",
                "Extra AC",
                "Breakfast",
                "Lunch",
                "Dinner",
                "Room Service",
                "Laundry",
                "Airport Transfer",
                "Mini Bar",
                "Spa / Wellness",
                "Parking",
                "Other"
        ));
        cbExtraService.getSelectionModel().selectFirst();

        tableBills.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> showDetail(b));
        reload();
    }

    @FXML
    private void onAddExtraCharge() {
        Bill selectedBill = tableBills.getSelectionModel().getSelectedItem();
        if (selectedBill == null) {
            showChargeMsg("Select a bill first.", false);
            return;
        }
        String service = cbExtraService.getValue();
        String amountText = tfExtraAmount.getText().trim();
        if (amountText.isEmpty()) {
            showChargeMsg("Enter an amount.", false);
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountText);
            if (amount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            showChargeMsg("Enter a valid positive amount.", false);
            return;
        }

        // Add to extra charges map
        extraCharges.computeIfAbsent(selectedBill.getId(), k -> new ArrayList<>())
                .add(new BillLine(service, amount));

        tfExtraAmount.clear();
        showChargeMsg("Added: " + service + " — Rs " + String.format("%.2f", amount), true);
        showDetail(selectedBill);
    }

    private void showDetail(Bill bill) {
        if (bill == null) {
            txtDetail.clear();
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Bill ID: ").append(bill.getId()).append("\n");
        sb.append("Guest:   ").append(bill.getCustomerName()).append("\n");
        sb.append("Room:    ").append(bill.getRoomNumber()).append("\n");
        sb.append("Issued:  ").append(FMT.format(bill.getIssuedAt())).append("\n\n");
        sb.append("--- Charges ---\n");

        double extraTotal = 0;
        bill.getLines().forEach(line ->
                sb.append(String.format("%-40s Rs %.2f%n", line.getDescription(), line.getAmount())));

        // Show extra charges if any
        List<BillLine> extras = extraCharges.get(bill.getId());
        if (extras != null && !extras.isEmpty()) {
            sb.append("\n--- Extra Charges ---\n");
            for (BillLine extra : extras) {
                sb.append(String.format("%-40s $%.2f%n", extra.getDescription(), extra.getAmount()));
            }
            extraTotal = extras.stream().mapToDouble(BillLine::getAmount).sum();
        }

        double newTotal = bill.getGrandTotal() + extraTotal;
        sb.append(String.format("%n%-40s Rs %.2f", "Subtotal", bill.getSubtotal()));
        sb.append(String.format("%n%-40s Rs %.2f", "Tax (10%%)", bill.getTax()));
        if (extraTotal > 0) {
            sb.append(String.format("%n%-40s Rs %.2f", "Extra charges", extraTotal));
        }
        sb.append(String.format("%n%-40s Rs %.2f%n", "GRAND TOTAL", newTotal));
        txtDetail.setText(sb.toString());
    }

    private void showChargeMsg(String msg, boolean success) {
        lblChargeMsg.setStyle(success ? "-fx-text-fill: #2ecc71;" : "-fx-text-fill: #e74c3c;");
        lblChargeMsg.setText(msg);
    }

    @FXML
    private void onReload() {
        reload();
    }

    private void reload() {
        var sorted = HotelRepository.getInstance().getBills().stream()
                .sorted((a, b) -> b.getIssuedAt().compareTo(a.getIssuedAt()))
                .collect(Collectors.toList());
        tableBills.setItems(FXCollections.observableArrayList(sorted));
    }

    @FXML
    private void onExportSelected() {
        Bill bill = tableBills.getSelectionModel().getSelectedItem();
        if (bill == null) {
            alert(Alert.AlertType.INFORMATION, "Select a bill to export.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export bill as text");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text", "*.txt"));
        chooser.setInitialFileName("bill-" + bill.getId() + ".txt");
        File file = chooser.showSaveDialog(tableBills.getScene().getWindow());
        if (file == null) return;

        List<BillLine> extras = extraCharges.getOrDefault(bill.getId(), List.of());
        double extraTotal = extras.stream().mapToDouble(BillLine::getAmount).sum();
        double grandTotal = bill.getGrandTotal() + extraTotal;

        try (BufferedWriter w = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            w.write("========== OSDL Hotel — Guest Folio ==========\n");
            w.write("Bill:    " + bill.getId() + "\n");
            w.write("Guest:   " + bill.getCustomerName() + "\n");
            w.write("Room:    " + bill.getRoomNumber() + "\n");
            w.write("Issued:  " + FMT.format(bill.getIssuedAt()) + "\n\n");
            w.write("--- Charges ---\n");
            for (BillLine line : bill.getLines()) {
                w.write(String.format("%-40s Rs %.2f%n", line.getDescription(), line.getAmount()));
            }
            if (!extras.isEmpty()) {
                w.write("\n--- Extra Charges ---\n");
                for (BillLine extra : extras) {
                    w.write(String.format("%-40s Rs %.2f%n", extra.getDescription(), extra.getAmount()));
                }
            }
            w.write(String.format("%n%-40s Rs %.2f%n", "Subtotal", bill.getSubtotal()));
            w.write(String.format("%-40s Rs %.2f%n", "Tax (10%)", bill.getTax()));
            if (extraTotal > 0) {
                w.write(String.format("%-40s Rs %.2f%n", "Extra charges", extraTotal));
            }
            w.write(String.format("%-40s Rs %.2f%n", "GRAND TOTAL", grandTotal));
            w.write("==============================================\n");
            w.write("Thank you for staying with us!\n");
        } catch (IOException e) {
            alert(Alert.AlertType.ERROR, "Could not write file: " + e.getMessage());
        }
    }

    private void alert(Alert.AlertType type, String msg) {
        Alert a = new Alert(type, msg, ButtonType.OK);
        a.showAndWait();
    }
}
