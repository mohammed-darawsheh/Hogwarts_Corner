package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.model.Supplier;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class SupplierCardController {

    @FXML private Button editSupplierBtn;
    @FXML private Label itemCount;
    @FXML private Button removeSupplierBtn;
    @FXML private Label supplierCode;
    @FXML private Label supplierEmail;
    @FXML private Label supplierName;
    @FXML private Label supplierPhone;

    private Supplier supplier;
    private Runnable refreshCallback;

    public void setSupplierData(Supplier supplier, Runnable refreshCallback) {
        this.supplier = supplier;
        this.refreshCallback = refreshCallback;

        this.supplierName.setText(supplier.getName());
        this.supplierCode.setText(supplier.getCode());
        this.supplierEmail.setText(supplier.getEmail());
        this.supplierPhone.setText(supplier.getPhoneNumber());
        this.itemCount.setText(String.valueOf(supplier.getItemCount()));
    }

    @FXML
    void openEditSupplierForm(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/hogwartscorner/views/SupplierForm.fxml"));
            Parent root = loader.load();

            SupplierFormController formController = loader.getController();
            formController.setEditMode(supplier);
            formController.setOnSaveCallback(refreshCallback);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Edit Supplier");
            stage.setScene(new Scene(root));
            stage.showAndWait();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void removeSupplier(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/hogwartscorner/views/Warning.fxml"));
            Parent root = loader.load();

            WarningController warningController = loader.getController();

            // Construct 2-line warning message based on itemCount
            String message = "Are you sure you want to permanently delete this supplier?";
            if (supplier.getItemCount() > 0) {
                String itemWord = supplier.getItemCount() == 1 ? "item" : "items";
                message += "\n" + supplier.getItemCount() + " " + itemWord + " cant have new stock ins until assigned to a new supplier";
            }

            warningController.setMessage(message);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Warning");
            stage.setScene(new Scene(root));
            stage.showAndWait();

            if (warningController.isConfirmed()) {
                executeDeletion();
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void executeDeletion() {
        String sql = "DELETE FROM gift_shop.supplier WHERE supplier_id = ?";
        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, supplier.getSupplierId());
            ps.executeUpdate();

            if (refreshCallback != null) {
                refreshCallback.run();
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}