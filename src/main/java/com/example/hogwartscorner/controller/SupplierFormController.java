package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.model.Supplier;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.regex.Pattern;

public class SupplierFormController {

    @FXML private Button cancelBtn;
    @FXML private Label codeWarning;
    @FXML private TextField countryCode;
    @FXML private Label emailWarning;
    @FXML private Label headerLabel;
    @FXML private TextField phoneNumber;
    @FXML private Label phoneWarning;
    @FXML private Button saveBtn;
    @FXML private TextField supplierCode;
    @FXML private TextField supplierEmail;
    @FXML private TextField supplierName;

    private boolean isEditMode = false;
    private int currentSupplierId = -1;
    private Runnable onSaveCallback;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[a-zA-Z]{2,}$");

    public void setOnSaveCallback(Runnable callback) {
        this.onSaveCallback = callback;
    }

    @FXML
    public void initialize() {
        setupListeners();


        codeWarning.setText("");
        emailWarning.setText("");
        phoneWarning.setText("");

        saveBtn.setDisable(true);

        cancelBtn.setOnAction(e -> closeStage());
        saveBtn.setOnAction(e -> handleSave());
    }

    public void setAddMode() {
        isEditMode = false;
        headerLabel.setText("New Supplier");
        countryCode.setText("970");
    }

    public void setEditMode(Supplier supplier) {
        isEditMode = true;
        this.currentSupplierId = supplier.getSupplierId();
        headerLabel.setText("Edit Supplier");

        supplierCode.setText(supplier.getCode());
        supplierName.setText(supplier.getName());
        supplierEmail.setText(supplier.getEmail());


        String rawPhone = supplier.getPhoneNumber().replace("+", "");
        String[] parts = rawPhone.split("-", 2);
        if (parts.length == 2) {
            countryCode.setText(parts[0]);
            phoneNumber.setText(parts[1]);
        } else {
            countryCode.setText("970");
            phoneNumber.setText(supplier.getPhoneNumber());
        }

        validateAllLive();
    }

    private void setupListeners() {

        supplierCode.setTextFormatter(new javafx.scene.control.TextFormatter<>(change -> {
            String newText = change.getControlNewText();
            if (newText.length() > 4) {
                return null;
            }
            change.setText(change.getText().toUpperCase());
            return change;
        }));


        supplierCode.textProperty().addListener((obs, oldVal, newVal) -> validateAllLive());


        countryCode.setTextFormatter(new javafx.scene.control.TextFormatter<>(change -> {
            String newText = change.getControlNewText();
            if (newText.matches("\\d*") && newText.length() <= 4) {
                return change;
            }
            return null;
        }));
        countryCode.textProperty().addListener((obs, oldVal, newVal) -> validateAllLive());


        phoneNumber.setTextFormatter(new javafx.scene.control.TextFormatter<>(change -> {

            String newDigits = change.getControlNewText().replaceAll("[^0-9]", "");


            if (newDigits.length() > 9) {
                return null;
            }


            String formatted = formatPhoneDigits(newDigits);


            change.setRange(0, change.getControlText().length());
            change.setText(formatted);


            int newCaretPosition = formatted.length();
            change.setCaretPosition(newCaretPosition);
            change.setAnchor(newCaretPosition);

            return change;
        }));

        phoneNumber.textProperty().addListener((obs, oldVal, newVal) -> validateAllLive());


        supplierName.textProperty().addListener((obs, oldVal, newVal) -> validateAllLive());
        supplierEmail.textProperty().addListener((obs, oldVal, newVal) -> validateAllLive());
    }

    private String formatPhoneDigits(String digits) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i == 2 || i == 5) sb.append("-");
            sb.append(digits.charAt(i));
        }
        return sb.toString();
    }

    private String getFullPhoneFormatted() {
        String cc = countryCode.getText().trim();
        String mainPhone = phoneNumber.getText().trim();
        return "+" + cc + "-" + mainPhone;
    }

    private void validateAllLive() {
        boolean isNameValid = !supplierName.getText().trim().isEmpty();


        String code = supplierCode.getText().trim();
        boolean isCodeValid = false;
        if (code.length() < 4) {
            codeWarning.setText(code.isEmpty() ? "" : "Code must be 4 characters");
        } else if (isDuplicate("code", code)) {
            codeWarning.setText("Code is already used");
        } else {
            codeWarning.setText("");
            isCodeValid = true;
        }


        String email = supplierEmail.getText().trim();
        boolean isEmailValid = false;
        if (email.isEmpty()) {
            emailWarning.setText("");
        } else if (!EMAIL_PATTERN.matcher(email).matches()) {
            emailWarning.setText("Invalid email format");
        } else if (isDuplicate("email", email)) {
            emailWarning.setText("Email is already used");
        } else {
            emailWarning.setText("");
            isEmailValid = true;
        }


        String digits = phoneNumber.getText().replaceAll("[^0-9]", "");
        String fullPhone = getFullPhoneFormatted();
        boolean isPhoneValid = false;

        if (countryCode.getText().trim().isEmpty() || digits.length() < 9) {
            phoneWarning.setText(digits.isEmpty() ? "" : "Incomplete phone number");
        } else if (isDuplicate("phone_number", fullPhone)) {
            phoneWarning.setText("Phone number is already used");
        } else {
            phoneWarning.setText("");
            isPhoneValid = true;
        }


        saveBtn.setDisable(!(isNameValid && isCodeValid && isEmailValid && isPhoneValid));
    }

    private boolean isDuplicate(String columnName, String value) {
        String sql = "SELECT COUNT(*) FROM gift_shop.supplier WHERE " + columnName + " = ? AND supplier_id != ?";
        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, value);
            ps.setInt(2, isEditMode ? currentSupplierId : -1);

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private void handleSave() {
        String code = supplierCode.getText().trim();
        String name = supplierName.getText().trim();
        String email = supplierEmail.getText().trim();
        String fullPhone = getFullPhoneFormatted();

        if (isEditMode) {
            String sql = "UPDATE gift_shop.supplier SET code = ?, name = ?, email = ?, phone_number = ? WHERE supplier_id = ?";
            try (Connection con = DBConnection.getInstance().getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setString(1, code);
                ps.setString(2, name);
                ps.setString(3, email);
                ps.setString(4, fullPhone);
                ps.setInt(5, currentSupplierId);
                ps.executeUpdate();

            } catch (SQLException e) {
                e.printStackTrace();
                return;
            }
        } else {
            String sql = "INSERT INTO gift_shop.supplier (code, name, email, phone_number) VALUES (?, ?, ?, ?)";
            try (Connection con = DBConnection.getInstance().getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setString(1, code);
                ps.setString(2, name);
                ps.setString(3, email);
                ps.setString(4, fullPhone);
                ps.executeUpdate();

            } catch (SQLException e) {
                e.printStackTrace();
                return;
            }
        }

        if (onSaveCallback != null) {
            onSaveCallback.run();
        }
        closeStage();
    }

    private void closeStage() {
        Stage stage = (Stage) cancelBtn.getScene().getWindow();
        stage.close();
    }
}