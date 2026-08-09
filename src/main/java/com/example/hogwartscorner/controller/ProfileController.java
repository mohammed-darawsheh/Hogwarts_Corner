package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.UserSession;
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
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ProfileController {

    @FXML
    private Label dateLabel;

    @FXML
    private Button editInfoBtn;

    @FXML
    private Label email;

    @FXML
    private Label firstName;

    @FXML
    private Label fullName;

    @FXML
    private Label hireDate;

    @FXML
    private Label lastName;

    @FXML
    private Label phone;

    @FXML
    private Button resetPassword;

    @FXML
    private Label role;

    @FXML
    private Label salary;

    @FXML
    private Label username;

    @FXML
    public void initialize() {
        dateLabel.setText(
                LocalDate.now().format(
                        DateTimeFormatter.ofPattern(
                                "EEEE, dd MMMM yyyy",
                                Locale.ENGLISH
                        )
                )
        );

        editInfoBtn.setOnAction(
                event -> openInformationForm()
        );

        loadProfileData();
    }

    private void loadProfileData() {
        if (!UserSession.isLoggedIn()) {
            clearProfile();
            editInfoBtn.setDisable(true);
            resetPassword.setDisable(true);
            return;
        }

        String sql =
                "SELECT first_name, last_name, phone_number, " +
                        "email, username, staff_role::text AS staff_role, " +
                        "salary, hire_date " +
                        "FROM gift_shop.staff_member " +
                        "WHERE staff_id = ?";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(
                        1,
                        UserSession.getCurrentUser().getStaffId()
                );

                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        clearProfile();
                        editInfoBtn.setDisable(true);
                        resetPassword.setDisable(true);
                        return;
                    }

                    String loadedFirstName =
                            result.getString("first_name");

                    String loadedLastName =
                            result.getString("last_name");

                    firstName.setText(loadedFirstName);
                    lastName.setText(loadedLastName);

                    fullName.setText(
                            loadedFirstName + " " + loadedLastName
                    );

                    username.setText(
                            result.getString("username")
                    );

                    role.setText(
                            formatRole(
                                    result.getString("staff_role")
                            )
                    );

                    email.setText(result.getString("email"));

                    phone.setText(
                            formatPhone(
                                    getDigits(
                                            result.getString(
                                                    "phone_number"
                                            )
                                    )
                            )
                    );

                    salary.setText(
                            formatSalary(
                                    result.getBigDecimal("salary")
                            )
                    );

                    LocalDate loadedHireDate =
                            result.getObject(
                                    "hire_date",
                                    LocalDate.class
                            );

                    hireDate.setText(
                            loadedHireDate.format(
                                    DateTimeFormatter.ofPattern(
                                            "dd / MM / yyyy"
                                    )
                            )
                    );

                    editInfoBtn.setDisable(false);
                    resetPassword.setDisable(false);
                }
            }

        } catch (SQLException exception) {
            clearProfile();
            editInfoBtn.setDisable(true);
            resetPassword.setDisable(true);
            exception.printStackTrace();
        }
    }

    private void openInformationForm() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/InformationForm.fxml"
                    )
            );

            Parent root = loader.load();

            InformationFormController controller =
                    loader.getController();

            controller.setOnSaveCallback(
                    this::loadProfileData
            );

            Stage stage = new Stage();
            stage.initOwner(editInfoBtn.getScene().getWindow());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Edit Personal Information");
            stage.setResizable(false);
            stage.setScene(new Scene(root));
            stage.showAndWait();

        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    @FXML
    void resetPasswordForm(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/resetPasswordForm.fxml"
                    )
            );

            Parent root = loader.load();

            Stage stage = new Stage();
            stage.initOwner(resetPassword.getScene().getWindow());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Reset Password");
            stage.setResizable(false);
            stage.setScene(new Scene(root));
            stage.showAndWait();

        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    private String formatRole(String databaseRole) {
        if ("general_manager".equals(databaseRole)) {
            return "General Manager";
        }

        if ("section_manager".equals(databaseRole)) {
            return "Section Manager";
        }

        if ("cashier".equals(databaseRole)) {
            return "Cashier";
        }

        return databaseRole == null ? "" : databaseRole;
    }

    private String formatSalary(BigDecimal amount) {
        if (amount == null) {
            return "";
        }

        DecimalFormat formatter =
                new DecimalFormat("#,##0.00");

        return "₪ " + formatter.format(amount);
    }

    private String formatPhone(String digits) {
        StringBuilder result = new StringBuilder();

        for (int index = 0; index < digits.length(); index++) {
            if (index == 3 || index == 6) {
                result.append("-");
            }

            result.append(digits.charAt(index));
        }

        return result.toString();
    }

    private String getDigits(String value) {
        if (value == null) {
            return "";
        }

        return value.replaceAll("[^0-9]", "");
    }

    private void clearProfile() {
        fullName.setText("");
        username.setText("");
        role.setText("");
        firstName.setText("");
        lastName.setText("");
        email.setText("");
        phone.setText("");
        salary.setText("");
        hireDate.setText("");
    }
}