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
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class SuppliersController {

    @FXML private Button addSupplierBtn;
    @FXML private Label dateLabel;
    @FXML private TextField searchBar;
    @FXML private VBox supplierCardsBox;

    @FXML
    public void initialize() {

        LocalDate today = LocalDate.now();
        dateLabel.setText(today.format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")));


        loadSupplierCards("");

        
        searchBar.textProperty().addListener((obs, oldVal, newVal) -> {
            loadSupplierCards(newVal != null ? newVal.trim() : "");
        });
    }

    public void loadSupplierCards(String query) {
        supplierCardsBox.getChildren().clear();

        String sql = "SELECT s.supplier_id, s.code, s.name, s.email, s.phone_number, " +
                "COUNT(its.item_id) AS item_count " +
                "FROM gift_shop.supplier s " +
                "LEFT JOIN gift_shop.\"item-supplier\" its ON s.supplier_id = its.supplier_id " +
                "WHERE LOWER(s.name) LIKE LOWER(?) OR LOWER(s.code) LIKE LOWER(?) OR LOWER(s.email) LIKE LOWER(?) " +
                "GROUP BY s.supplier_id, s.code, s.name, s.email, s.phone_number " +
                "ORDER BY s.supplier_id ASC";

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            String searchPattern = "%" + query + "%";
            ps.setString(1, searchPattern);
            ps.setString(2, searchPattern);
            ps.setString(3, searchPattern);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Supplier supplier = new Supplier(
                        rs.getInt("supplier_id"),
                        rs.getString("code"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("phone_number"),
                        rs.getInt("item_count")
                );

                FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/hogwartscorner/views/SupplierCard.fxml"));
                Parent cardNode = loader.load();

                SupplierCardController cardController = loader.getController();
                cardController.setSupplierData(supplier, () -> loadSupplierCards(searchBar.getText()));

                supplierCardsBox.getChildren().add(cardNode);
            }

        } catch (SQLException | IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void openAddSupplierForm(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/hogwartscorner/views/SupplierForm.fxml"));
            Parent root = loader.load();

            SupplierFormController formController = loader.getController();
            formController.setAddMode();
            formController.setOnSaveCallback(() -> loadSupplierCards(searchBar.getText()));

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("New Supplier");
            stage.setScene(new Scene(root));
            stage.showAndWait();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}