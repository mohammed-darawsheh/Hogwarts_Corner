package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.report.SectionPerformanceReportViewer;
import com.example.hogwartscorner.report.StaffManagementReportViewer;
import com.example.hogwartscorner.report.StoreHealthReportViewer;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class GMReportsController {

    @FXML
    private Label dateLabel;

    @FXML
    private DatePicker endDate;

    @FXML
    private Button getReport;

    @FXML
    private Label shopLabel;

    @FXML
    private DatePicker startDate;

    @FXML
    private DatePicker staffStartDate;

    @FXML
    private DatePicker staffEndDate;

    @FXML
    private Button getStaffReport;

    @FXML
    private DatePicker sectionStartDate;

    @FXML
    private DatePicker sectionEndDate;

    @FXML
    private Button getSectionReport;

    @FXML
    private void initialize() {
        LocalDate today = LocalDate.now();
        LocalDate firstDayOfMonth = today.withDayOfMonth(1);

        dateLabel.setText(today.format(DateTimeFormatter.ofPattern("dd MMMM yyyy")));

        startDate.setValue(firstDayOfMonth);
        endDate.setValue(today);
        staffStartDate.setValue(firstDayOfMonth);
        staffEndDate.setValue(today);
        sectionStartDate.setValue(firstDayOfMonth);
        sectionEndDate.setValue(today);
    }

    @FXML
    void printReport(ActionEvent event) {
        LocalDate start = startDate.getValue();
        LocalDate end = endDate.getValue();

        if (!isValidRange(start, end)) {
            return;
        }

        StoreHealthReportViewer.show(start, end);
    }

    @FXML
    void printStaffReport(ActionEvent event) {
        LocalDate start = staffStartDate.getValue();
        LocalDate end = staffEndDate.getValue();

        if (!isValidRange(start, end)) {
            return;
        }

        StaffManagementReportViewer.show(start, end);
    }

    @FXML
    void printSectionReport(ActionEvent event) {
        LocalDate start = sectionStartDate.getValue();
        LocalDate end = sectionEndDate.getValue();

        if (!isValidRange(start, end)) {
            return;
        }

        SectionPerformanceReportViewer.show(start, end);
    }

    private boolean isValidRange(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            showError("Please select both the start date and end date.");
            return false;
        }

        if (start.isAfter(end)) {
            showError("The start date cannot be after the end date.");
            return false;
        }

        return true;
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Invalid date range");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
