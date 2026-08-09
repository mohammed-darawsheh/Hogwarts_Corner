package com.example.hogwartscorner.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;

public class WarningController {

    @FXML
    private Button cancelBtn;

    @FXML
    private Button processBtn;

    @FXML
    private Label warningMsg;

    @FXML
    private Label warningTitle;

    private boolean confirmed = false;

    public void setMessage(String message) {
        warningMsg.setText(message);
    }

    public void configure(
            String title,
            String message,
            String confirmButtonText,
            String cancelButtonText
    ) {
        warningTitle.setText(title);
        warningMsg.setText(message);
        processBtn.setText(confirmButtonText);
        cancelBtn.setText(cancelButtonText);
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    @FXML
    void handleProcess(ActionEvent event) {
        confirmed = true;
        closeStage();
    }

    @FXML
    void handleCancel(ActionEvent event) {
        confirmed = false;
        closeStage();
    }

    private void closeStage() {
        Stage stage = (Stage) cancelBtn.getScene().getWindow();
        stage.close();
    }
}