package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.UserSession;
import com.example.hogwartscorner.security.PasswordHasher;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class loginController {

    @FXML
    private TextField emailTextField;

    @FXML
    private PasswordField password;

    @FXML
    private TextField visiblePassword;

    @FXML
    private SVGPath eyeIcon;

    @FXML
    private Label wrongUserOrPass;

    private boolean passwordVisible = false;

    @FXML
    private void initialize() {
        wrongUserOrPass.setText("");

        wrongUserOrPass.setStyle(
                "-fx-text-fill: red;" +
                        "-fx-font-size: 12px;"
        );

        visiblePassword.textProperty().bindBidirectional(
                password.textProperty()
        );

        emailTextField.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        wrongUserOrPass.setText("")
        );

        password.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        wrongUserOrPass.setText("")
        );
    }

    @FXML
    private void togglePasswordVisibility() {
        passwordVisible = !passwordVisible;

        if (passwordVisible) {
            visiblePassword.setVisible(true);
            visiblePassword.setManaged(true);

            password.setVisible(false);
            password.setManaged(false);

            visiblePassword.requestFocus();
            visiblePassword.positionCaret(
                    visiblePassword.getText().length()
            );

            eyeIcon.setContent(
                    "M2.1 3.5L20.5 21.9L21.9 20.5L3.5 2.1Z " +
                            "M12 4.5C7.3 4.5 3.2 7.4 1.5 12 " +
                            "C2.3 14.2 3.7 16 5.4 17.3L7 15.7 " +
                            "C5.7 14.8 4.7 13.5 4 12 " +
                            "C5.5 8.8 8.5 6.5 12 6.5 " +
                            "C13.4 6.5 14.7 6.9 15.8 7.5L17.3 6 " +
                            "C15.8 5 14 4.5 12 4.5Z " +
                            "M18.6 8.7L17 10.3C17.5 10.8 17.8 11.4 18 12 " +
                            "C16.5 15.2 13.5 17.5 10 17.5 " +
                            "C9.4 17.5 8.8 17.4 8.2 17.2L6.6 18.8 " +
                            "C8.2 19.3 10 19.5 12 19.5 " +
                            "C16.7 19.5 20.8 16.6 22.5 12 " +
                            "C21.7 10.7 20.4 9.6 18.6 8.7Z"
            );
        } else {
            password.setVisible(true);
            password.setManaged(true);

            visiblePassword.setVisible(false);
            visiblePassword.setManaged(false);

            password.requestFocus();
            password.positionCaret(
                    password.getText().length()
            );

            eyeIcon.setContent(
                    "M12 4.5C7.3 4.5 3.2 7.4 1.5 12" +
                            "c1.7 4.6 5.8 7.5 10.5 7.5" +
                            "s8.8-2.9 10.5-7.5" +
                            "C20.8 7.4 16.7 4.5 12 4.5z" +
                            "m0 12.5a5 5 0 1 1 0-10 5 5 0 0 1 0 10z" +
                            "m0-8a3 3 0 1 0 0 6 3 3 0 0 0 0-6z"
            );
        }
    }

    @FXML
    void loginAction(ActionEvent event) {
        UserSession.clearSession();

        String usernameOrEmail =
                emailTextField.getText() == null
                        ? ""
                        : emailTextField.getText().trim();

        String enteredPassword =
                password.getText() == null
                        ? ""
                        : password.getText();

        if (usernameOrEmail.isEmpty() ||
                enteredPassword.isEmpty()) {
            showLoginError();
            return;
        }

        String sql =
                "SELECT staff_id, first_name, last_name, " +
                        "email, username, password_hash, " +
                        "staff_role, staff_state " +
                        "FROM gift_shop.staff_member " +
                        "WHERE LOWER(username) = LOWER(?) " +
                        "OR LOWER(email) = LOWER(?)";

        try {
            Connection con =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement ps =
                         con.prepareStatement(sql)) {

                ps.setString(1, usernameOrEmail);
                ps.setString(2, usernameOrEmail);

                try (ResultSet rs = ps.executeQuery()) {

                    if (!rs.next()) {
                        password.clear();
                        showLoginError();
                        return;
                    }

                    String storedHash =
                            rs.getString("password_hash");

                    if (!PasswordHasher.checkPassword(
                            enteredPassword,
                            storedHash
                    )) {
                        password.clear();
                        showLoginError();
                        return;
                    }

                    String state =
                            rs.getString("staff_state");

                    if ("INACTIVE".equalsIgnoreCase(state)) {
                        wrongUserOrPass.setText(
                                "Your account is inactive. Contact the general manager."
                        );
                        return;
                    }

                    String role =
                            rs.getString("staff_role");

                    String page =
                            getPageForRole(role);

                    if (page == null) {
                        showLoginError();
                        return;
                    }

                    UserSession.createSession(
                            rs.getInt("staff_id"),
                            rs.getString("first_name"),
                            rs.getString("last_name"),
                            rs.getString("email"),
                            rs.getString("username"),
                            role
                    );

                    openMainPage(event, page);
                }
            }

        } catch (SQLException exception) {
            exception.printStackTrace();

            wrongUserOrPass.setText(
                    "Could not connect to the database"
            );

        } catch (Exception exception) {
            UserSession.clearSession();
            exception.printStackTrace();

            wrongUserOrPass.setText(
                    "Could not open the main page"
            );
        }
    }

    private void showLoginError() {
        wrongUserOrPass.setText(
                "Wrong username/email or password"
        );
    }

    private String getPageForRole(String role) {
        if ("general_manager".equals(role)) {
            return "GMMain.fxml";
        }

        if ("section_manager".equals(role)) {
            return "SMMain.fxml";
        }

        if ("cashier".equals(role)) {
            return "CashierMain.fxml";
        }

        return null;
    }

    private void openMainPage(
            ActionEvent event,
            String page
    ) throws Exception {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource(
                        "/com/example/hogwartscorner/views/"
                                + page
                )
        );

        Parent root = loader.load();

        Stage stage =
                (Stage) ((Node) event.getSource())
                        .getScene()
                        .getWindow();

        stage.setScene(new Scene(root));
        stage.show();
    }
}