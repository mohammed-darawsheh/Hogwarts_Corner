package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.UserSession;
import com.example.hogwartscorner.report.SectionInventoryReportViewer;
import com.example.hogwartscorner.report.SectionSalesReportViewer;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class SMReportsController {

    @FXML
    private Label dateLabel;

    @FXML
    private DatePicker salesStartDate;

    @FXML
    private DatePicker salesEndDate;

    @FXML
    private Button getSalesReport;

    @FXML
    private DatePicker inventoryStartDate;

    @FXML
    private DatePicker inventoryEndDate;

    @FXML
    private Button getInventoryReport;

    @FXML
    private void initialize() {
        LocalDate today = LocalDate.now();
        LocalDate firstDayOfMonth = today.withDayOfMonth(1);

        dateLabel.setText(
                today.format(DateTimeFormatter.ofPattern("dd MMMM yyyy"))
        );

        salesStartDate.setValue(firstDayOfMonth);
        salesEndDate.setValue(today);
        inventoryStartDate.setValue(firstDayOfMonth);
        inventoryEndDate.setValue(today);
    }

    @FXML
    void printSalesReport(ActionEvent event) {
        if (!isSectionManagerLoggedIn()) {
            return;
        }

        LocalDate start = salesStartDate.getValue();
        LocalDate end = salesEndDate.getValue();

        if (!isValidRange(start, end)) {
            return;
        }

        SectionSalesReportViewer.show(
                UserSession.getCurrentUser().getStaffId(),
                start,
                end
        );
    }

    @FXML
    void printInventoryReport(ActionEvent event) {
        if (!isSectionManagerLoggedIn()) {
            return;
        }

        LocalDate start = inventoryStartDate.getValue();
        LocalDate end = inventoryEndDate.getValue();

        if (!isValidRange(start, end)) {
            return;
        }

        SectionInventoryReportViewer.show(
                UserSession.getCurrentUser().getStaffId(),
                start,
                end
        );
    }

    private boolean isSectionManagerLoggedIn() {
        if (!UserSession.isLoggedIn()
                || !"section_manager".equals(
                UserSession.getCurrentUser().getRole()
        )) {
            showError(
                    "Access denied",
                    "A section manager must be logged in to open this report."
            );
            return false;
        }

        return true;
    }

    private boolean isValidRange(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            showError(
                    "Invalid date range",
                    "Please select both the start date and end date."
            );
            return false;
        }

        if (start.isAfter(end)) {
            showError(
                    "Invalid date range",
                    "The start date cannot be after the end date."
            );
            return false;
        }

        return true;
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
