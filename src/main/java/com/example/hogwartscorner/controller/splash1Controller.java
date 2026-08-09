package com.example.hogwartscorner.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class splash1Controller {
    @FXML
    private Label welcomeText;

    @FXML
    protected void onHelloButtonClick() {
        welcomeText.setText("Welcome to JavaFX Application!");
    }
}
