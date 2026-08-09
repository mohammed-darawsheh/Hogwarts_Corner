package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.model.Item;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

import java.math.RoundingMode;

public class SaleItemController {

    @FXML
    private Button decrement;

    @FXML
    private Button increment;

    @FXML
    private Label itemName;

    @FXML
    private Label itemPrice;

    @FXML
    private Label quantity;

    @FXML
    private Button remove;

    private Runnable onIncrement;
    private Runnable onDecrement;
    private Runnable onRemove;

    public void configure(
            Item item,
            int currentQuantity,
            Runnable onIncrement,
            Runnable onDecrement,
            Runnable onRemove
    ) {
        this.onIncrement = onIncrement;
        this.onDecrement = onDecrement;
        this.onRemove = onRemove;

        itemName.setText(item.getName());
        itemPrice.setText(
                item.getSellingPrice()
                        .setScale(2, RoundingMode.HALF_UP)
                        .toPlainString()
                        + " ₪ each"
        );

        updateQuantity(currentQuantity, item.getStockQuantity());
    }

    public void updateQuantity(int currentQuantity, int stockQuantity) {
        quantity.setText(String.valueOf(currentQuantity));
        decrement.setDisable(currentQuantity <= 1);
        increment.setDisable(currentQuantity >= stockQuantity);
    }

    @FXML
    private void decrementQuantity(ActionEvent event) {
        if (onDecrement != null) {
            onDecrement.run();
        }
    }

    @FXML
    private void incrementQuantity(ActionEvent event) {
        if (onIncrement != null) {
            onIncrement.run();
        }
    }

    @FXML
    private void removeItem(ActionEvent event) {
        if (onRemove != null) {
            onRemove.run();
        }
    }
}