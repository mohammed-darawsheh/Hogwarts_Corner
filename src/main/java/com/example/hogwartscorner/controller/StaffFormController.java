package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.model.SectionOption;
import com.example.hogwartscorner.security.PasswordHasher;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.regex.Pattern;

public class StaffFormController {

    @FXML
    private Button cancelBtn;

    @FXML
    private ChoiceBox<Object> choice;

    @FXML
    private TextField email;

    @FXML
    private Label emailWarning;

    @FXML
    private TextField firstName;

    @FXML
    private Label headerLabel;

    @FXML
    private TextField lastName;

    @FXML
    private Label lbl;

    @FXML
    private TextField officePhone;

    @FXML
    private VBox officePhoneBox;

    @FXML
    private Label officePhoneWarning;

    @FXML
    private PasswordField password;

    @FXML
    private TextField personalPhone;

    @FXML
    private Label personalPhoneWarning;

    @FXML
    private ChoiceBox<String> role;

    @FXML
    private TextField salary;

    @FXML
    private Label salaryW;
    @FXML
    private Button saveBtn;

    @FXML
    private TextField username;

    @FXML
    private Label usernameWarning;

    private static final String SECTION_MANAGER = "Section Manager";
    private static final String CASHIER = "Cashier";
    private static final String NOT_ASSIGNED = "-Not assigned-";

    private static final String ROTATING_FULL_TIME =
            "Rotating full-time";

    private static final String FIXED_PART_TIME =
            "fixed part-time";

    private static final String FIXED_SPLIT_SHIFT =
            "fixed split-shift";

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private Runnable onSaveCallback;

    public void setOnSaveCallback(Runnable onSaveCallback) {
        this.onSaveCallback = onSaveCallback;
    }

    @FXML
    public void initialize() {
        headerLabel.setText("New Staff Member");

        clearWarnings();
        setupTextFormatters();
        setupListeners();
        setupRoleChoice();

        hideRoleDetails();
        saveBtn.setDisable(true);

        cancelBtn.setOnAction(event -> closeWindow());
        saveBtn.setOnAction(event -> handleSave());

        resizeForm();
    }

    private void setupRoleChoice() {
        role.getItems().setAll(
                SECTION_MANAGER,
                CASHIER
        );

        role.setValue(null);
    }

    private void setupTextFormatters() {
        setMaximumLength(firstName, 50);
        setMaximumLength(lastName, 50);
        setMaximumLength(username, 50);
        setMaximumLength(email, 100);
        setMaximumLength(password, 255);

        personalPhone.setTextFormatter(
                new TextFormatter<>(change -> {
                    String digits = change
                            .getControlNewText()
                            .replaceAll("[^0-9]", "");

                    if (digits.length() > 10) {
                        return null;
                    }

                    return replaceWithFormattedText(
                            change,
                            formatPersonalPhone(digits)
                    );
                })
        );

        officePhone.setTextFormatter(
                new TextFormatter<>(change -> {
                    String digits = change
                            .getControlNewText()
                            .replaceAll("[^0-9]", "");

                    if (digits.length() > 9) {
                        return null;
                    }

                    return replaceWithFormattedText(
                            change,
                            formatOfficePhone(digits)
                    );
                })
        );

        salary.setTextFormatter(
                new TextFormatter<>(change -> {
                    String newText =
                            change.getControlNewText();

                    if (newText.matches(
                            "\\d{0,5}(\\.\\d{0,2})?"
                    )) {
                        return change;
                    }

                    return null;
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

    private TextFormatter.Change replaceWithFormattedText(
            TextFormatter.Change change,
            String formattedText
    ) {
        change.setRange(
                0,
                change.getControlText().length()
        );

        change.setText(formattedText);
        change.setCaretPosition(formattedText.length());
        change.setAnchor(formattedText.length());

        return change;
    }

    private String formatPersonalPhone(String digits) {
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < digits.length(); i++) {
            if (i == 3 || i == 6) {
                result.append("-");
            }

            result.append(digits.charAt(i));
        }

        return result.toString();
    }

    private String formatOfficePhone(String digits) {
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < digits.length(); i++) {
            if (i == 2 || i == 5) {
                result.append("-");
            }

            result.append(digits.charAt(i));
        }

        return result.toString();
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

        username.textProperty().addListener(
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

        password.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        validateAllLive()
        );

        salary.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        validateAllLive()
        );

        officePhone.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        validateAllLive()
        );

        choice.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        validateAllLive()
        );

        role.valueProperty().addListener(
                (observable, oldValue, newValue) -> {
                    updateRoleDetails(newValue);
                    validateAllLive();
                }
        );
    }

    private void updateRoleDetails(String selectedRole) {
        choice.getItems().clear();
        choice.setValue(null);

        officePhone.clear();
        officePhoneWarning.setText("");

        if (SECTION_MANAGER.equals(selectedRole)) {
            lbl.setText("Section");

            setNodeShown(lbl, true);
            setNodeShown(choice, true);
            setNodeShown(officePhoneBox, true);

            loadAvailableSections();

            choice.setValue(NOT_ASSIGNED);

        } else if (CASHIER.equals(selectedRole)) {
            lbl.setText("Shift type");

            setNodeShown(lbl, true);
            setNodeShown(choice, true);
            setNodeShown(officePhoneBox, false);

            choice.getItems().setAll(
                    ROTATING_FULL_TIME,
                    FIXED_PART_TIME,
                    FIXED_SPLIT_SHIFT
            );

        } else {
            hideRoleDetails();
        }

        resizeForm();
    }

    private void hideRoleDetails() {
        setNodeShown(lbl, false);
        setNodeShown(choice, false);
        setNodeShown(officePhoneBox, false);
    }

    private void setNodeShown(
            Node node,
            boolean shown
    ) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    private void resizeForm() {
        if (officePhoneBox.getParent()
                instanceof Region) {

            Region root =
                    (Region) officePhoneBox.getParent();

            root.setPrefHeight(
                    Region.USE_COMPUTED_SIZE
            );
        }

        Platform.runLater(() -> {
            if (saveBtn.getScene() != null
                    && saveBtn.getScene().getWindow()
                    instanceof Stage) {

                Stage stage =
                        (Stage) saveBtn
                                .getScene()
                                .getWindow();

                stage.sizeToScene();
            }
        });
    }

    private void loadAvailableSections() {
        choice.getItems().setAll(NOT_ASSIGNED);

        String sql =
                "SELECT s.section_id, s.code, s.name " +
                        "FROM gift_shop.\"section\" s " +
                        "LEFT JOIN gift_shop.\"manager-section\" ms " +
                        "ON ms.section_id = s.section_id " +
                        "WHERE ms.section_id IS NULL " +
                        "ORDER BY s.code";

        try (
                Connection connection =
                        DBConnection
                                .getInstance()
                                .getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet result =
                        statement.executeQuery()
        ) {
            while (result.next()) {
                SectionOption section =
                        new SectionOption(
                                result.getInt("section_id"),
                                result.getString("code").trim(),
                                result.getString("name")
                        );

                choice.getItems().add(section);
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
        }
    }

    private void validateAllLive() {
        boolean namesValid =
                !firstName.getText().trim().isEmpty()
                        && !lastName
                        .getText()
                        .trim()
                        .isEmpty();

        boolean usernameValid =
                validateUsername();

        boolean emailValid =
                validateEmail();

        boolean personalPhoneValid =
                validatePersonalPhone();

        boolean passwordValid =
                !password.getText().isEmpty();

        boolean salaryValid =
                validateSalary();

        boolean roleValid =
                role.getValue() != null;

        boolean roleDetailsValid =
                validateRoleDetails();

        boolean formValid =
                namesValid
                        && usernameValid
                        && emailValid
                        && personalPhoneValid
                        && passwordValid
                        && salaryValid
                        && roleValid
                        && roleDetailsValid;

        saveBtn.setDisable(!formValid);
    }

    private boolean validateUsername() {
        String value = username.getText().trim();

        if (value.isEmpty()) {
            usernameWarning.setText("");
            return false;
        }

        if (value.length() < 2) {
            usernameWarning.setText(
                    "Username must be at least 2 characters"
            );
            return false;
        }

        if (!value.matches("[A-Za-z0-9]+")) {
            usernameWarning.setText(
                    "Only letters and numbers are allowed"
            );
            return false;
        }

        if (!value.matches(".*[A-Za-z].*")) {
            usernameWarning.setText(
                    "Username must contain at least one letter"
            );
            return false;
        }

        if (isStaffValueDuplicate("username", value)) {
            usernameWarning.setText(
                    "Username is already used"
            );
            return false;
        }

        usernameWarning.setText("");
        return true;
    }

    private boolean validateEmail() {
        String value =
                email.getText().trim();

        if (value.isEmpty()) {
            emailWarning.setText("");
            return false;
        }

        if (!EMAIL_PATTERN
                .matcher(value)
                .matches()) {

            emailWarning.setText(
                    "Invalid email format"
            );

            return false;
        }

        if (isStaffValueDuplicate(
                "email",
                value
        )) {
            emailWarning.setText(
                    "Email is already used"
            );

            return false;
        }

        emailWarning.setText("");
        return true;
    }

    private boolean validatePersonalPhone() {
        String digits =
                getDigits(personalPhone.getText());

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

        if (isPhoneDuplicate(
                "staff_member",
                "phone_number",
                digits
        )) {
            personalPhoneWarning.setText(
                    "Phone number is already used"
            );

            return false;
        }

        personalPhoneWarning.setText("");
        return true;
    }

    private boolean validateSalary() {
        String value = salary.getText().trim();

        if (value.isEmpty()) {
            salaryW.setText("");
            return false;
        }

        try {
            BigDecimal amount = new BigDecimal(value);
            BigDecimal minimum = new BigDecimal("1880");
            BigDecimal maximum = new BigDecimal("15000");

            if (amount.compareTo(minimum) < 0
                    || amount.compareTo(maximum) > 0) {

                salaryW.setText(
                        "Salary must be between 1880 and 15000"
                );

                return false;
            }

            salaryW.setText("");
            return true;

        } catch (NumberFormatException exception) {
            salaryW.setText(
                    "Salary must be between 1880 and 15000"
            );

            return false;
        }
    }

    private boolean validateRoleDetails() {
        if (SECTION_MANAGER.equals(
                role.getValue()
        )) {
            String digits =
                    getDigits(officePhone.getText());

            if (digits.isEmpty()) {
                officePhoneWarning.setText("");
                return false;
            }

            if (digits.length() != 9) {
                officePhoneWarning.setText(
                        "Office phone must contain 9 digits"
                );

                return false;
            }

            if (isPhoneDuplicate(
                    "section_manager",
                    "office_phone_number",
                    digits
            )) {
                officePhoneWarning.setText(
                        "Office phone number is already used"
                );

                return false;
            }

            officePhoneWarning.setText("");
            return true;
        }

        officePhoneWarning.setText("");

        if (CASHIER.equals(role.getValue())) {
            return choice.getValue()
                    instanceof String;
        }

        return false;
    }

    private boolean isStaffValueDuplicate(
            String column,
            String value
    ) {
        String sql =
                "SELECT COUNT(*) " +
                        "FROM gift_shop.staff_member " +
                        "WHERE LOWER(" + column + ") = LOWER(?)";

        try (
                Connection connection =
                        DBConnection
                                .getInstance()
                                .getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setString(1, value);

            try (
                    ResultSet result =
                            statement.executeQuery()
            ) {
                return result.next()
                        && result.getInt(1) > 0;
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    private boolean isPhoneDuplicate(
            String table,
            String column,
            String digits
    ) {
        String sql =
                "SELECT COUNT(*) " +
                        "FROM gift_shop." + table + " " +
                        "WHERE regexp_replace(" +
                        column +
                        ", '[^0-9]', '', 'g') = ?";

        try (
                Connection connection =
                        DBConnection
                                .getInstance()
                                .getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setString(1, digits);

            try (
                    ResultSet result =
                            statement.executeQuery()
            ) {
                return result.next()
                        && result.getInt(1) > 0;
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    private void handleSave() {
        validateAllLive();

        if (saveBtn.isDisable()) {
            return;
        }

        Connection connection = null;
        boolean saved = false;

        try {
            connection =
                    DBConnection
                            .getInstance()
                            .getConnection();

            connection.setAutoCommit(false);

            int staffId =
                    insertStaffMember(connection);

            if (CASHIER.equals(role.getValue())) {
                insertCashier(
                        connection,
                        staffId
                );

            } else {
                insertSectionManager(
                        connection,
                        staffId
                );
            }

            connection.commit();
            connection.setAutoCommit(true);

            saved = true;

        } catch (SQLException exception) {
            if (connection != null) {
                try {
                    connection.rollback();

                } catch (
                        SQLException rollbackException
                ) {
                    rollbackException.printStackTrace();
                }
            }

            showDatabaseError(exception);
            exception.printStackTrace();

        } finally {
            if (connection != null) {
                try {
                    if (!connection.isClosed()) {
                        connection.setAutoCommit(true);
                    }

                } catch (SQLException exception) {
                    exception.printStackTrace();
                }
            }
        }

        if (saved) {
            if (onSaveCallback != null) {
                onSaveCallback.run();
            }

            closeWindow();
        }
    }

    private int insertStaffMember(
            Connection connection
    ) throws SQLException {

        String sql =
                "INSERT INTO gift_shop.staff_member " +
                        "(first_name, last_name, phone_number, " +
                        "email, username, password_hash, " +
                        "staff_role, salary) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?) " +
                        "RETURNING staff_id";

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setString(
                    1,
                    firstName.getText().trim()
            );

            statement.setString(
                    2,
                    lastName.getText().trim()
            );

            statement.setString(
                    3,
                    getDigits(personalPhone.getText())
            );

            statement.setString(
                    4,
                    email.getText().trim()
            );

            statement.setString(
                    5,
                    username.getText().trim()
            );

            statement.setString(
                    6,
                    PasswordHasher.hashPassword(
                            password.getText()
                    )
            );

            statement.setObject(
                    7,
                    getDatabaseRole(),
                    Types.OTHER
            );

            statement.setBigDecimal(
                    8,
                    new BigDecimal(
                            salary.getText().trim()
                    )
            );

            try (
                    ResultSet result =
                            statement.executeQuery()
            ) {
                result.next();

                return result.getInt("staff_id");
            }
        }
    }

    private void insertCashier(
            Connection connection,
            int staffId
    ) throws SQLException {

        String sql =
                "INSERT INTO gift_shop.cashier " +
                        "(cashier_id, staff_id, shift_type) " +
                        "VALUES (?, ?, ?)";

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setInt(1, staffId);
            statement.setInt(2, staffId);

            statement.setObject(
                    3,
                    choice.getValue().toString(),
                    Types.OTHER
            );

            statement.executeUpdate();
        }
    }

    private void insertSectionManager(
            Connection connection,
            int staffId
    ) throws SQLException {

        String managerSql =
                "INSERT INTO gift_shop.section_manager " +
                        "(manager_id, staff_id, " +
                        "office_phone_number) " +
                        "VALUES (?, ?, ?)";

        try (
                PreparedStatement statement =
                        connection.prepareStatement(
                                managerSql
                        )
        ) {
            statement.setInt(1, staffId);
            statement.setInt(2, staffId);

            statement.setString(
                    3,
                    getDigits(officePhone.getText())
            );

            statement.executeUpdate();
        }

        if (choice.getValue()
                instanceof SectionOption) {

            SectionOption selectedSection =
                    (SectionOption) choice.getValue();

            String sectionSql =
                    "INSERT INTO " +
                            "gift_shop.\"manager-section\" " +
                            "(section_id, manager_id) " +
                            "VALUES (?, ?)";

            try (
                    PreparedStatement statement =
                            connection.prepareStatement(
                                    sectionSql
                            )
            ) {
                statement.setInt(
                        1,
                        selectedSection.getSectionId()
                );

                statement.setInt(
                        2,
                        staffId
                );

                statement.executeUpdate();
            }
        }
    }

    private String getDatabaseRole() {
        if (SECTION_MANAGER.equals(
                role.getValue()
        )) {
            return "section_manager";
        }

        return "cashier";
    }

    private void showDatabaseError(
            SQLException exception
    ) {
        String message =
                exception.getMessage() == null
                        ? ""
                        : exception
                        .getMessage()
                        .toLowerCase();

        if (message.contains("username")) {
            usernameWarning.setText(
                    "Username is already used"
            );

        } else if (message.contains("email")) {
            emailWarning.setText(
                    "Email is already used"
            );

        } else if (
                message.contains(
                        "office_phone_number"
                )
        ) {
            officePhoneWarning.setText(
                    "Office phone number is already used"
            );

        } else if (
                message.contains("phone_number")
        ) {
            personalPhoneWarning.setText(
                    "Phone number is already used"
            );

        } else {
            usernameWarning.setText(
                    "Could not save staff member"
            );
        }

        saveBtn.setDisable(true);
    }

    private String getDigits(String value) {
        if (value == null) {
            return "";
        }

        return value.replaceAll("[^0-9]", "");
    }

    private void clearWarnings() {
        usernameWarning.setText("");
        emailWarning.setText("");
        personalPhoneWarning.setText("");
        officePhoneWarning.setText("");
        salaryW.setText("");
    }

    private void closeWindow() {
        Stage stage =
                (Stage) cancelBtn
                        .getScene()
                        .getWindow();

        stage.close();
    }
}