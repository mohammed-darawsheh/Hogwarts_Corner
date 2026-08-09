package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.UserSession;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.regex.Pattern;

public class InformationFormController {

    @FXML
    private Button cancelBtn;

    @FXML
    private TextField email;

    @FXML
    private Label emailWarning;

    @FXML
    private TextField firstName;

    @FXML
    private Label formWarning;

    @FXML
    private TextField lastName;

    @FXML
    private TextField personalPhone;

    @FXML
    private Label personalPhoneWarning;

    @FXML
    private Button saveBtn;

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private int staffId = -1;
    private String originalFirstName = "";
    private String originalLastName = "";
    private String originalEmail = "";
    private String originalPhoneDigits = "";
    private boolean loading;
    private Runnable onSaveCallback;

    public void setOnSaveCallback(Runnable callback) {
        this.onSaveCallback = callback;
    }

    @FXML
    public void initialize() {
        clearWarnings();
        setupTextFormatters();
        setupListeners();

        saveBtn.setDisable(true);

        cancelBtn.setOnAction(event -> closeWindow());
        saveBtn.setOnAction(event -> handleSave());

        loadCurrentUserData();
    }

    private void setupTextFormatters() {
        setMaximumLength(firstName, 50);
        setMaximumLength(lastName, 50);
        setMaximumLength(email, 100);

        personalPhone.setTextFormatter(
                new TextFormatter<>(change -> {
                    String digits = change
                            .getControlNewText()
                            .replaceAll("[^0-9]", "");

                    if (digits.length() > 10) {
                        return null;
                    }

                    String formatted = formatPhone(digits);

                    change.setRange(
                            0,
                            change.getControlText().length()
                    );

                    change.setText(formatted);
                    change.setCaretPosition(formatted.length());
                    change.setAnchor(formatted.length());

                    return change;
                })
        );
    }

    private void setMaximumLength(
            TextField field,
            int maximumLength
    ) {
        field.setTextFormatter(
                new TextFormatter<>(change ->
                        change.getControlNewText().length()
                                <= maximumLength
                                ? change
                                : null
                )
        );
    }

    private void setupListeners() {
        firstName.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        validateAllLive()
        );

        lastName.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        validateAllLive()
        );

        email.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        validateAllLive()
        );

        personalPhone.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        validateAllLive()
        );
    }

    private void loadCurrentUserData() {
        if (!UserSession.isLoggedIn()) {
            formWarning.setText("No active user session");
            saveBtn.setDisable(true);
            return;
        }

        staffId = UserSession.getCurrentUser().getStaffId();

        String sql =
                "SELECT first_name, last_name, email, phone_number " +
                        "FROM gift_shop.staff_member " +
                        "WHERE staff_id = ?";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, staffId);

                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        formWarning.setText(
                                "Staff member was not found"
                        );
                        return;
                    }

                    loading = true;

                    originalFirstName =
                            result.getString("first_name");

                    originalLastName =
                            result.getString("last_name");

                    originalEmail = result.getString("email");

                    originalPhoneDigits = getDigits(
                            result.getString("phone_number")
                    );

                    firstName.setText(originalFirstName);
                    lastName.setText(originalLastName);
                    email.setText(originalEmail);

                    personalPhone.setText(
                            formatPhone(originalPhoneDigits)
                    );

                    loading = false;
                    validateAllLive();
                }
            }

        } catch (SQLException exception) {
            loading = false;
            formWarning.setText(
                    "Could not load personal information"
            );
            exception.printStackTrace();
        }
    }

    private void validateAllLive() {
        if (loading || staffId < 0) {
            saveBtn.setDisable(true);
            return;
        }

        formWarning.setText("");

        boolean namesValid =
                !firstName.getText().trim().isEmpty()
                        && !lastName.getText().trim().isEmpty();

        boolean emailValid = validateEmail();
        boolean phoneValid = validatePhone();
        boolean informationChanged = hasChanges();

        saveBtn.setDisable(
                !(namesValid
                        && emailValid
                        && phoneValid
                        && informationChanged)
        );
    }

    private boolean validateEmail() {
        String value = email.getText().trim();

        if (value.isEmpty()) {
            emailWarning.setText("");
            return false;
        }

        if (!EMAIL_PATTERN.matcher(value).matches()) {
            emailWarning.setText("Invalid email format");
            return false;
        }

        if (isEmailDuplicate(value)) {
            emailWarning.setText("Email is already used");
            return false;
        }

        emailWarning.setText("");
        return true;
    }

    private boolean validatePhone() {
        String digits = getDigits(personalPhone.getText());

        if (digits.isEmpty()) {
            personalPhoneWarning.setText("");
            return false;
        }

        if (digits.length() != 10) {
            personalPhoneWarning.setText(
                    "Phone number must contain 10 digits"
            );
            return false;
        }

        if (isPhoneDuplicate(digits)) {
            personalPhoneWarning.setText(
                    "Phone number is already used"
            );
            return false;
        }

        personalPhoneWarning.setText("");
        return true;
    }

    private boolean isEmailDuplicate(String value) {
        String sql =
                "SELECT COUNT(*) " +
                        "FROM gift_shop.staff_member " +
                        "WHERE LOWER(email) = LOWER(?) " +
                        "AND staff_id <> ?";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, value);
                statement.setInt(2, staffId);

                try (ResultSet result = statement.executeQuery()) {
                    return result.next()
                            && result.getInt(1) > 0;
                }
            }

        } catch (SQLException exception) {
            formWarning.setText(
                    "Could not validate email"
            );
            exception.printStackTrace();
            return true;
        }
    }

    private boolean isPhoneDuplicate(String digits) {
        String sql =
                "SELECT COUNT(*) " +
                        "FROM gift_shop.staff_member " +
                        "WHERE regexp_replace(" +
                        "phone_number, '[^0-9]', '', 'g') = ? " +
                        "AND staff_id <> ?";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, digits);
                statement.setInt(2, staffId);

                try (ResultSet result = statement.executeQuery()) {
                    return result.next()
                            && result.getInt(1) > 0;
                }
            }

        } catch (SQLException exception) {
            formWarning.setText(
                    "Could not validate phone number"
            );
            exception.printStackTrace();
            return true;
        }
    }

    private boolean hasChanges() {
        return !firstName.getText().trim().equals(
                originalFirstName
        )
                || !lastName.getText().trim().equals(
                originalLastName
        )
                || !email.getText().trim().equals(
                originalEmail
        )
                || !getDigits(personalPhone.getText()).equals(
                originalPhoneDigits
        );
    }

    private void handleSave() {
        validateAllLive();

        if (saveBtn.isDisable()) {
            return;
        }

        String newFirstName = firstName.getText().trim();
        String newLastName = lastName.getText().trim();
        String newEmail = email.getText().trim();
        String newPhone = getDigits(personalPhone.getText());

        String sql =
                "UPDATE gift_shop.staff_member SET " +
                        "first_name = ?, last_name = ?, " +
                        "email = ?, phone_number = ? " +
                        "WHERE staff_id = ?";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, newFirstName);
                statement.setString(2, newLastName);
                statement.setString(3, newEmail);
                statement.setString(4, newPhone);
                statement.setInt(5, staffId);

                statement.executeUpdate();
            }

            UserSession currentUser =
                    UserSession.getCurrentUser();

            UserSession.createSession(
                    staffId,
                    newFirstName,
                    newLastName,
                    newEmail,
                    currentUser.getUsername(),
                    currentUser.getRole()
            );

            if (onSaveCallback != null) {
                onSaveCallback.run();
            }

            closeWindow();

        } catch (SQLException exception) {
            showDatabaseError(exception);
            exception.printStackTrace();
        }
    }

    private void showDatabaseError(SQLException exception) {
        String message = exception.getMessage() == null
                ? ""
                : exception.getMessage().toLowerCase();

        if (message.contains("email")) {
            emailWarning.setText("Email is already used");
        } else if (message.contains("phone_number")) {
            personalPhoneWarning.setText(
                    "Phone number is already used"
            );
        } else {
            formWarning.setText(
                    "Could not update personal information"
            );
        }

        saveBtn.setDisable(true);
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

    private void clearWarnings() {
        emailWarning.setText("");
        personalPhoneWarning.setText("");
        formWarning.setText("");
    }

    private void closeWindow() {
        Stage stage =
                (Stage) cancelBtn.getScene().getWindow();

        stage.close();
    }
}