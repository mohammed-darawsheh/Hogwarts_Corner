package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.UserSession;
import com.example.hogwartscorner.security.PasswordHasher;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextFormatter;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class ResetPasswordController {

    @FXML
    private Button cancelBtn;

    @FXML
    private PasswordField confirmPass;

    @FXML
    private Label headerLabel;

    @FXML
    private PasswordField newPass;

    @FXML
    private Button saveBtn;

    @FXML
    private Label warning;

    @FXML
    public void initialize() {
        headerLabel.setText("Reset Password");
        warning.setText("");
        saveBtn.setDisable(true);

        newPass.setTextFormatter(
                maximumLengthFormatter(255)
        );

        confirmPass.setTextFormatter(
                maximumLengthFormatter(255)
        );

        newPass.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        validatePassword()
        );

        confirmPass.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        validatePassword()
        );

        cancelBtn.setOnAction(event -> closeWindow());
        saveBtn.setOnAction(event -> handleSave());
    }

    private TextFormatter<String> maximumLengthFormatter(
            int maximumLength
    ) {
        return new TextFormatter<>(change ->
                change.getControlNewText().length()
                        <= maximumLength
                        ? change
                        : null
        );
    }

    private void validatePassword() {
        String password = newPass.getText();
        String confirmation = confirmPass.getText();

        if (password.isEmpty()) {
            warning.setText("");
            saveBtn.setDisable(true);
            return;
        }

        boolean hasMinimumLength = password.length() >= 8;
        boolean hasLetter = password.matches(".*[A-Za-z].*");
        boolean hasNumber = password.matches(".*[0-9].*");
        boolean hasSpecialCharacter =
                password.matches(".*[^A-Za-z0-9].*");

        boolean acceptable =
                hasMinimumLength && hasLetter && hasNumber;

        boolean passwordsMatch =
                !confirmation.isEmpty()
                        && password.equals(confirmation);

        if (!confirmation.isEmpty() && !passwordsMatch) {
            setWarning(
                    "Passwords do not match",
                    "#D32F2F"
            );
        } else if (!acceptable) {
            setWarning("Weak password", "#D32F2F");
        } else if (hasSpecialCharacter) {
            setWarning("Strong password", "#2E7D32");
        } else {
            setWarning("Medium password", "#EF8C00");
        }

        saveBtn.setDisable(
                !acceptable || !passwordsMatch
        );
    }

    private void setWarning(String text, String color) {
        warning.setText(text);
        warning.setStyle(
                "-fx-font-family: 'century gothic';" +
                        "-fx-font-size: 12px;" +
                        "-fx-text-fill: " + color + ";"
        );
    }

    private void handleSave() {
        validatePassword();

        if (saveBtn.isDisable()
                || !UserSession.isLoggedIn()) {
            return;
        }

        if (!showConfirmationWarning()) {
            return;
        }

        String sql =
                "UPDATE gift_shop.staff_member " +
                        "SET password_hash = ? " +
                        "WHERE staff_id = ?";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(
                        1,
                        PasswordHasher.hashPassword(
                                newPass.getText()
                        )
                );

                statement.setInt(
                        2,
                        UserSession.getCurrentUser().getStaffId()
                );

                statement.executeUpdate();
            }

            closeWindow();

        } catch (SQLException exception) {
            setWarning(
                    "Could not reset password",
                    "#D32F2F"
            );
            saveBtn.setDisable(true);
            exception.printStackTrace();
        }
    }

    private boolean showConfirmationWarning() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/Warning.fxml"
                    )
            );

            Parent root = loader.load();

            WarningController controller =
                    loader.getController();

            controller.setMessage(
                    "Are you sure you want to reset your password?"
            );

            Stage stage = new Stage();
            stage.initOwner(saveBtn.getScene().getWindow());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Warning");
            stage.setResizable(false);
            stage.setScene(new Scene(root));
            stage.showAndWait();

            return controller.isConfirmed();

        } catch (IOException exception) {
            setWarning(
                    "Could not open confirmation warning",
                    "#D32F2F"
            );
            exception.printStackTrace();
            return false;
        }
    }

    private void closeWindow() {
        Stage stage =
                (Stage) cancelBtn.getScene().getWindow();

        stage.close();
    }
}