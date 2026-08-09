package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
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

public class SectionsController {

    @FXML
    private Button addSectionBtn;

    @FXML
    private Label dateLabel;

    @FXML
    private TextField searchBar;

    @FXML
    private VBox sectionCardsBox;

    @FXML
    public void initialize() {

        LocalDate today = LocalDate.now();
        dateLabel.setText(today.format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")));


        loadSectionCards("");


        searchBar.textProperty().addListener((observable, oldValue, newValue) -> {
            loadSectionCards(newValue != null ? newValue.trim() : "");
        });
    }

    private void loadSectionCards(String query) {
        sectionCardsBox.getChildren().clear();

        String sql = "SELECT s.section_id, s.code, s.name, " +
                "st.first_name, st.last_name, ms.manager_id, " +
                "COUNT(si.item_id) AS item_count " +
                "FROM gift_shop.\"section\" s " +
                "LEFT JOIN gift_shop.\"manager-section\" ms ON s.section_id = ms.section_id " +
                "LEFT JOIN gift_shop.section_manager sm ON ms.manager_id = sm.manager_id " +
                "LEFT JOIN gift_shop.staff_member st ON sm.staff_id = st.staff_id " +
                "LEFT JOIN gift_shop.\"section-item\" si ON s.section_id = si.section_id " +
                "WHERE LOWER(s.name) LIKE LOWER(?) OR LOWER(s.code) LIKE LOWER(?) " +
                "GROUP BY s.section_id, s.code, s.name, st.first_name, st.last_name, ms.manager_id " +
                "ORDER BY s.section_id ASC";

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            String searchPattern = "%" + query + "%";
            ps.setString(1, searchPattern);
            ps.setString(2, searchPattern);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                int sectionId = rs.getInt("section_id");
                String code = rs.getString("code");
                String name = rs.getString("name");
                String firstName = rs.getString("first_name");
                String lastName = rs.getString("last_name");

                Integer managerId = (Integer) rs.getObject("manager_id");
                int itemCount = rs.getInt("item_count");

                String managerName = null;
                if (firstName != null && lastName != null) {
                    managerName = firstName + " " + lastName;
                }


                FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/hogwartscorner/views/SectionCard.fxml"));
                Parent cardNode = loader.load();

                SectionCardController cardController = loader.getController();
                cardController.setSectionData(sectionId, name, code, managerName, managerId, itemCount, () -> loadSectionCards(searchBar.getText()));

                sectionCardsBox.getChildren().add(cardNode);
            }

        } catch (SQLException | IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void openAddSectionForm(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/hogwartscorner/views/SectionForm.fxml"));
            Parent root = loader.load();

            SectionFormController formController = loader.getController();
            formController.setAddMode();
            formController.setOnSaveCallback(() -> loadSectionCards(searchBar.getText()));

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("New Section");
            stage.setScene(new Scene(root));
            stage.showAndWait();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}