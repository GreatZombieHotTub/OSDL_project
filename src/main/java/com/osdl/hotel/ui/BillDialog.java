package com.osdl.hotel.ui;

import com.osdl.hotel.model.Bill;
import com.osdl.hotel.model.BillLine;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

import java.time.format.DateTimeFormatter;

final class BillDialog {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private BillDialog() {
    }

    static void show(Bill bill) {
        StringBuilder text = new StringBuilder();
        text.append("Guest: ").append(bill.getCustomerName()).append("\n");
        text.append("Room: ").append(bill.getRoomNumber()).append("\n");
        text.append("Issued: ").append(FMT.format(bill.getIssuedAt())).append("\n\n");
        for (BillLine line : bill.getLines()) {
            text.append(String.format("%-40s %10.2f\n", line.getDescription(), line.getAmount()));
        }
        text.append("\n");
        text.append(String.format("Subtotal: %.2f\n", bill.getSubtotal()));
        text.append(String.format("Tax:      %.2f\n", bill.getTax()));
        text.append(String.format("Total:    %.2f\n", bill.getGrandTotal()));

        TextArea area = new TextArea(text.toString());
        area.setEditable(false);
        area.setWrapText(true);
        area.setMaxWidth(Double.MAX_VALUE);
        area.setMaxHeight(Double.MAX_VALUE);
        GridPane.setVgrow(area, Priority.ALWAYS);
        GridPane.setHgrow(area, Priority.ALWAYS);

        Alert alert = new Alert(Alert.AlertType.INFORMATION, null, ButtonType.OK);
        alert.setTitle("Bill");
        alert.setHeaderText("Checkout complete — Bill " + bill.getId());
        alert.getDialogPane().setContent(area);
        alert.getDialogPane().setExpandableContent(null);
        alert.setResizable(true);
        alert.showAndWait();
    }
}
