package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.model.ManagerItem;
import javafx.beans.value.ChangeListener;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.sql.*;
import java.util.Objects;

public class SectionFormController {

    @FXML
    private Button cancelBtn;

    @FXML
    private Label codeWarning;

    @FXML
    private Label headerLabel;

    @FXML
    private Button saveBtn;

    @FXML
    private VBox sectionBox;

    @FXML
    private TextField sectionCode;

    @FXML
    private ChoiceBox<Object> sectionManager;

    @FXML
    private TextField sectionName;

    private Integer editingSectionId = null;
    private String originalCode = "";
    private Runnable onSaveCallback;

    private final Object NOT_ASSIGNED = "-Not assigned-";

    public void setOnSaveCallback(Runnable callback) {
        this.onSaveCallback = callback;
    }

    @FXML
    public void initialize() {
        setupCodeFormatting();
        setupLiveValidation();

        cancelBtn.setOnAction(e -> closeWindow());
        saveBtn.setOnAction(this::handleSave);
    }

    public void setAddMode() {
        this.editingSectionId = null;
        headerLabel.setText("New Section");
        loadManagers(null);
        validateInputs();
    }

    public void setEditMode(int sectionId, String name, String code, Integer currentManagerId) {
        this.editingSectionId = sectionId;
        this.originalCode = code;
        headerLabel.setText("Edit Section");

        sectionName.setText(name);
        sectionCode.setText(code);

        loadManagers(currentManagerId);
        validateInputs();
    }

    private void setupCodeFormatting() {

        sectionCode.textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null) {
                String upper = newValue.toUpperCase();
                if (upper.length() > 3) {
                    upper = upper.substring(0, 3);
                }
                if (!upper.equals(newValue)) {
                    sectionCode.setText(upper);
                    sectionCode.positionCaret(upper.length());
                }
            }
        });
    }

    private void setupLiveValidation() {
        ChangeListener<String> listener = (obs, oldVal, newVal) -> validateInputs();
        sectionName.textProperty().addListener(listener);
        sectionCode.textProperty().addListener(listener);
    }

    private void validateInputs() {
        String name = sectionName.getText() != null ? sectionName.getText().trim() : "";
        String code = sectionCode.getText() != null ? sectionCode.getText().trim() : "";

        boolean isValid = true;
        codeWarning.setText("");

        if (name.isEmpty() || code.isEmpty() || code.length() < 3) {
            isValid = false;
        } else {

            if (isCodeDuplicate(code)) {
                codeWarning.setText("Section code is already in use.");
                isValid = false;
            }
        }

        saveBtn.setDisable(!isValid);
    }

    private boolean isCodeDuplicate(String code) {
        if (editingSectionId != null && code.equalsIgnoreCase(originalCode)) {
            return false;
        }

        String sql = "SELECT COUNT(*) FROM gift_shop.\"section\" WHERE UPPER(code) = UPPER(?)";
        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, code);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private void loadManagers(Integer currentManagerId) {
        sectionManager.getItems().clear();
        sectionManager.getItems().add(NOT_ASSIGNED);


        String sql = "SELECT sm.manager_id, st.first_name, st.last_name " +
                "FROM gift_shop.section_manager sm " +
                "JOIN gift_shop.staff_member st ON sm.staff_id = st.staff_id " +
                "LEFT JOIN gift_shop.\"manager-section\" ms ON sm.manager_id = ms.manager_id " +
                "WHERE ms.section_id IS NULL OR ms.manager_id = ?";

        ManagerItem selectedManager = null;

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setObject(1, currentManagerId, Types.INTEGER);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                int id = rs.getInt("manager_id");
                String fullName = rs.getString("first_name") + " " + rs.getString("last_name");
                ManagerItem item = new ManagerItem(id, fullName);
                sectionManager.getItems().add(item);

                if (currentManagerId != null && currentManagerId == id) {
                    selectedManager = item;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        if (selectedManager != null) {
            sectionManager.setValue(selectedManager);
        } else {
            sectionManager.setValue(NOT_ASSIGNED);
        }
    }

    private void handleSave(ActionEvent event) {
        String name = sectionName.getText().trim();
        String code = sectionCode.getText().trim().toUpperCase();
        Object selectedObj = sectionManager.getValue();
        Integer managerId = (selectedObj instanceof ManagerItem) ? ((ManagerItem) selectedObj).getManagerId() : null;

        Connection con = null;
        try {
            con = DBConnection.getInstance().getConnection();
            con.setAutoCommit(false);

            if (editingSectionId == null) {

                String insertSectionSql = "INSERT INTO gift_shop.\"section\" (code, name) VALUES (?, ?) RETURNING section_id";
                int newSectionId;
                try (PreparedStatement ps = con.prepareStatement(insertSectionSql)) {
                    ps.setString(1, code);
                    ps.setString(2, name);
                    ResultSet rs = ps.executeQuery();
                    rs.next();
                    newSectionId = rs.getInt(1);
                }

                if (managerId != null) {
                    String insertManagerSql = "INSERT INTO gift_shop.\"manager-section\" (section_id, manager_id) VALUES (?, ?)";
                    try (PreparedStatement ps = con.prepareStatement(insertManagerSql)) {
                        ps.setInt(1, newSectionId);
                        ps.setInt(2, managerId);
                        ps.executeUpdate();
                    }
                }
            } else {

                String updateSectionSql = "UPDATE gift_shop.\"section\" SET code = ?, name = ? WHERE section_id = ?";
                try (PreparedStatement ps = con.prepareStatement(updateSectionSql)) {
                    ps.setString(1, code);
                    ps.setString(2, name);
                    ps.setInt(3, editingSectionId);
                    ps.executeUpdate();
                }


                String deleteManagerSql = "DELETE FROM gift_shop.\"manager-section\" WHERE section_id = ?";
                try (PreparedStatement ps = con.prepareStatement(deleteManagerSql)) {
                    ps.setInt(1, editingSectionId);
                    ps.executeUpdate();
                }

                if (managerId != null) {
                    String insertManagerSql = "INSERT INTO gift_shop.\"manager-section\" (section_id, manager_id) VALUES (?, ?)";
                    try (PreparedStatement ps = con.prepareStatement(insertManagerSql)) {
                        ps.setInt(1, editingSectionId);
                        ps.setInt(2, managerId);
                        ps.executeUpdate();
                    }
                }
            }

            con.commit();
            con.setAutoCommit(true);

            if (onSaveCallback != null) {
                onSaveCallback.run();
            }
            closeWindow();

        } catch (SQLException e) {
            if (con != null) {
                try { con.rollback(); con.setAutoCommit(true); } catch (SQLException ex) { ex.printStackTrace(); }
            }
            e.printStackTrace();
        }
    }

    private void closeWindow() {
        Stage stage = (Stage) cancelBtn.getScene().getWindow();
        stage.close();
    }
}