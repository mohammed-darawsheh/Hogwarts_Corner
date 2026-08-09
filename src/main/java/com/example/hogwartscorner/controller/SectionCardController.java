package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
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
import java.sql.ResultSet;
import java.sql.SQLException;

public class SectionCardController {

    @FXML
    private Button editSectionBtn;

    @FXML
    private Label itemCount;

    @FXML
    private Label managerInfo;

    @FXML
    private Button removeSectionBtn;

    @FXML
    private Label sectionCode;

    @FXML
    private Label sectionName;

    private int sectionId;
    private Integer managerId;
    private int totalItems = 0;
    private Runnable refreshCallback;

    public void setSectionData(int id, String name, String code, String managerName, Integer managerId, int count, Runnable refreshCallback) {
        this.sectionId = id;
        this.managerId = managerId;
        this.totalItems = count;
        this.refreshCallback = refreshCallback;

        this.sectionName.setText(name);
        this.sectionCode.setText(code);
        this.itemCount.setText(String.valueOf(count));

        if (managerName != null && !managerName.trim().isEmpty()) {
            this.managerInfo.setText("Managed by: " + managerName);
        } else {
            this.managerInfo.setText("No manager assigned");
        }
    }

    @FXML
    void openEditSectionForm(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/hogwartscorner/views/SectionForm.fxml"));
            Parent root = loader.load();

            SectionFormController formController = loader.getController();
            formController.setEditMode(sectionId, sectionName.getText(), sectionCode.getText(), managerId);
            formController.setOnSaveCallback(refreshCallback);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Edit Section");
            stage.setScene(new Scene(root));
            stage.showAndWait();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void removeSection(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/hogwartscorner/views/Warning.fxml"));
            Parent root = loader.load();

            WarningController warningController = loader.getController();


            String message;
            if (totalItems > 0) {
                message = "Are you sure you want to permanently delete this section? " + totalItems + " items will be deactivated.";
            } else {
                message = "Are you sure you want to permanently delete this section?";
            }

            warningController.setMessage(message);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Warning");
            stage.setScene(new Scene(root));
            stage.showAndWait();

            if (warningController.isConfirmed()) {
                executeDeletionAndDeactivation();
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void executeDeletionAndDeactivation() {
        Connection con = null;
        try {
            con = DBConnection.getInstance().getConnection();
            con.setAutoCommit(false);


            String deactivateItemsSql = "UPDATE gift_shop.item SET item_state = 'INACTIVE' " +
                    "WHERE item_id IN (SELECT item_id FROM gift_shop.\"section-item\" WHERE section_id = ?)";
            try (PreparedStatement ps = con.prepareStatement(deactivateItemsSql)) {
                ps.setInt(1, sectionId);
                ps.executeUpdate();
            }


            String deleteSectionSql = "DELETE FROM gift_shop.\"section\" WHERE section_id = ?";
            try (PreparedStatement ps = con.prepareStatement(deleteSectionSql)) {
                ps.setInt(1, sectionId);
                ps.executeUpdate();
            }

            con.commit();
            con.setAutoCommit(true);

            if (refreshCallback != null) {
                refreshCallback.run();
            }

        } catch (SQLException e) {
            if (con != null) {
                try { con.rollback(); con.setAutoCommit(true); } catch (SQLException ex) { ex.printStackTrace(); }
            }
            e.printStackTrace();
        }
    }
}