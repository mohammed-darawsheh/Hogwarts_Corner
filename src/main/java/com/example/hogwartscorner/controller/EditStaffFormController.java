package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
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
import javafx.scene.layout.GridPane;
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

public class EditStaffFormController {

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
    private Label roleLabel;

    @FXML
    private Label roleWarning;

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

    private static final String GENERAL_MANAGER =
            "General Manager";

    private static final String SECTION_MANAGER =
            "Section Manager";

    private static final String CASHIER =
            "Cashier";

    private static final String NOT_ASSIGNED =
            "-Not assigned-";

    private static final String ROTATING_FULL_TIME =
            "Rotating full-time";

    private static final String FIXED_PART_TIME =
            "fixed part-time";

    private static final String FIXED_SPLIT_SHIFT =
            "fixed split-shift";

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private int staffId = -1;
    private String originalRole;
    private Integer currentSectionId;
    private boolean loading;
    private Runnable onSaveCallback;

    public void setOnSaveCallback(Runnable callback) {
        this.onSaveCallback = callback;
    }

    @FXML
    public void initialize() {
        headerLabel.setText("Edit Staff Member");

        clearWarnings();
        setupTextFormatters();
        setupListeners();

        role.getItems().setAll(
                SECTION_MANAGER,
                CASHIER
        );

        setNodeShown(roleLabel, false);
        setNodeShown(role, false);
        GridPane.setColumnIndex(lbl, 0);
        GridPane.setColumnIndex(choice, 0);

        hideRoleDetails();
        saveBtn.setDisable(true);

        cancelBtn.setOnAction(event -> closeWindow());
        saveBtn.setOnAction(event -> handleSave());

        resizeForm();
    }

    public void setStaff(int staffId) {
        this.staffId = staffId;
        loadStaffData();
    }

    private void loadStaffData() {
        String sql =
                "SELECT st.first_name, st.last_name, " +
                        "st.phone_number, st.email, st.username, " +
                        "st.salary, " +
                        "st.staff_role::text AS staff_role, " +
                        "c.shift_type::text AS shift_type, " +
                        "sm.office_phone_number, ms.section_id " +
                        "FROM gift_shop.staff_member st " +
                        "LEFT JOIN gift_shop.cashier c " +
                        "ON c.staff_id = st.staff_id " +
                        "LEFT JOIN gift_shop.section_manager sm " +
                        "ON sm.staff_id = st.staff_id " +
                        "LEFT JOIN gift_shop.\"manager-section\" ms " +
                        "ON ms.manager_id = sm.manager_id " +
                        "WHERE st.staff_id = ?";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, staffId);

                try (ResultSet result =
                             statement.executeQuery()) {

                    if (!result.next()) {
                        roleWarning.setText(
                                "Staff member was not found"
                        );
                        return;
                    }

                    loading = true;

                    originalRole =
                            result.getString("staff_role");

                    int sectionIdValue =
                            result.getInt("section_id");

                    currentSectionId = result.wasNull()
                            ? null
                            : sectionIdValue;

                    firstName.setText(
                            result.getString("first_name")
                    );

                    lastName.setText(
                            result.getString("last_name")
                    );

                    email.setText(
                            result.getString("email")
                    );

                    personalPhone.setText(
                            formatPersonalPhone(
                                    getDigits(
                                            result.getString(
                                                    "phone_number"
                                            )
                                    )
                            )
                    );

                    username.setText(
                            result.getString("username")
                    );

                    salary.setText(
                            result.getBigDecimal("salary")
                                    .stripTrailingZeros()
                                    .toPlainString()
                    );

                    password.clear();

                    if ("general_manager".equals(
                            originalRole
                    )) {
                        if (!role.getItems().contains(
                                GENERAL_MANAGER
                        )) {
                            role.getItems().add(
                                    0,
                                    GENERAL_MANAGER
                            );
                        }

                        role.setValue(GENERAL_MANAGER);
                        role.setDisable(true);
                        hideRoleDetails();

                    } else if ("section_manager".equals(
                            originalRole
                    )) {
                        role.setValue(SECTION_MANAGER);
                        updateRoleDetails(SECTION_MANAGER);

                        officePhone.setText(
                                formatOfficePhone(
                                        getDigits(
                                                result.getString(
                                                        "office_phone_number"
                                                )
                                        )
                                )
                        );

                        selectCurrentSection();

                    } else {
                        role.setValue(CASHIER);
                        updateRoleDetails(CASHIER);

                        choice.setValue(
                                result.getString("shift_type")
                        );
                    }

                    loading = false;
                    validateAllLive();
                    resizeForm();
                }
            }

        } catch (SQLException exception) {
            loading = false;
            roleWarning.setText(
                    "Could not load staff member"
            );
            exception.printStackTrace();
        }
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
                    if (!loading) {
                        currentSectionId = null;
                        updateRoleDetails(newValue);
                        validateAllLive();
                    }
                }
        );
    }

    private void updateRoleDetails(String selectedRole) {
        choice.getItems().clear();
        choice.setValue(null);

        officePhone.clear();
        officePhoneWarning.setText("");
        roleWarning.setText("");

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

    private void setNodeShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    private void resizeForm() {
        if (officePhoneBox.getParent()
                instanceof Region) {

            Region root =
                    (Region) officePhoneBox.getParent();

            root.setPrefHeight(Region.USE_COMPUTED_SIZE);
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
                        "OR ms.manager_id = ? " +
                        "ORDER BY s.code";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, staffId);

                try (ResultSet result =
                             statement.executeQuery()) {

                    while (result.next()) {
                        choice.getItems().add(
                                new SectionOption(
                                        result.getInt("section_id"),
                                        result.getString("code").trim(),
                                        result.getString("name")
                                )
                        );
                    }
                }
            }

        } catch (SQLException exception) {
            roleWarning.setText(
                    "Could not load sections"
            );
            exception.printStackTrace();
        }
    }

    private void selectCurrentSection() {
        if (currentSectionId == null) {
            choice.setValue(NOT_ASSIGNED);
            return;
        }

        for (Object item : choice.getItems()) {
            if (item instanceof SectionOption) {
                SectionOption section =
                        (SectionOption) item;

                if (section.getSectionId()
                        == currentSectionId) {
                    choice.setValue(section);
                    return;
                }
            }
        }

        choice.setValue(NOT_ASSIGNED);
    }

    private void validateAllLive() {
        if (loading || staffId < 0) {
            saveBtn.setDisable(true);
            return;
        }

        boolean namesValid =
                !firstName.getText().trim().isEmpty()
                        && !lastName
                        .getText()
                        .trim()
                        .isEmpty();

        boolean usernameValid = validateUsername();
        boolean emailValid = validateEmail();
        boolean personalPhoneValid =
                validatePersonalPhone();
        boolean salaryValid = validateSalary();
        boolean roleValid = role.getValue() != null;
        boolean roleDetailsValid = validateRoleDetails();

        boolean formValid =
                namesValid
                        && usernameValid
                        && emailValid
                        && personalPhoneValid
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
        String value = email.getText().trim();

        if (value.isEmpty()) {
            emailWarning.setText("");
            return false;
        }

        if (!EMAIL_PATTERN.matcher(value).matches()) {
            emailWarning.setText("Invalid email format");
            return false;
        }

        if (isStaffValueDuplicate("email", value)) {
            emailWarning.setText("Email is already used");
            return false;
        }

        emailWarning.setText("");
        return true;
    }

    private boolean validatePersonalPhone() {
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

        if (isPhoneDuplicate(
                "staff_member",
                "phone_number",
                "staff_id",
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
        if (GENERAL_MANAGER.equals(role.getValue())) {
            officePhoneWarning.setText("");
            return true;
        }

        if (SECTION_MANAGER.equals(role.getValue())) {
            String digits = getDigits(officePhone.getText());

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
                    "staff_id",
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
            return choice.getValue() instanceof String
                    && !NOT_ASSIGNED.equals(choice.getValue());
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
                        "WHERE LOWER(" + column + ") = LOWER(?) " +
                        "AND staff_id <> ?";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, value);
                statement.setInt(2, staffId);

                try (ResultSet result =
                             statement.executeQuery()) {

                    return result.next()
                            && result.getInt(1) > 0;
                }
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    private boolean isPhoneDuplicate(
            String table,
            String column,
            String idColumn,
            String digits
    ) {
        String sql =
                "SELECT COUNT(*) " +
                        "FROM gift_shop." + table + " " +
                        "WHERE regexp_replace(" +
                        column +
                        ", '[^0-9]', '', 'g') = ? " +
                        "AND " + idColumn + " <> ?";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, digits);
                statement.setInt(2, staffId);

                try (ResultSet result =
                             statement.executeQuery()) {

                    return result.next()
                            && result.getInt(1) > 0;
                }
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    private void handleSave() {
        roleWarning.setText("");
        validateAllLive();

        if (saveBtn.isDisable()) {
            return;
        }

        Connection connection = null;

        try {
            connection =
                    DBConnection.getInstance().getConnection();

            connection.setAutoCommit(false);

            updateStaffMember(connection);
            updateRoleData(connection);

            connection.commit();
            connection.setAutoCommit(true);

            if (onSaveCallback != null) {
                onSaveCallback.run();
            }

            closeWindow();

        } catch (SQLException exception) {
            if (connection != null) {
                try {
                    connection.rollback();
                    connection.setAutoCommit(true);

                } catch (SQLException rollbackException) {
                    rollbackException.printStackTrace();
                }
            }

            showDatabaseError(exception);
            exception.printStackTrace();
        }
    }

    private void updateStaffMember(Connection connection)
            throws SQLException {

        boolean passwordChanged =
                !password.getText().isEmpty();

        String sql;

        if (passwordChanged) {
            sql =
                    "UPDATE gift_shop.staff_member SET " +
                            "first_name = ?, last_name = ?, " +
                            "phone_number = ?, email = ?, " +
                            "username = ?, password_hash = ?, " +
                            "staff_role = ?, salary = ? " +
                            "WHERE staff_id = ?";
        } else {
            sql =
                    "UPDATE gift_shop.staff_member SET " +
                            "first_name = ?, last_name = ?, " +
                            "phone_number = ?, email = ?, " +
                            "username = ?, staff_role = ?, " +
                            "salary = ? WHERE staff_id = ?";
        }

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            int parameter = 1;

            statement.setString(
                    parameter++,
                    firstName.getText().trim()
            );

            statement.setString(
                    parameter++,
                    lastName.getText().trim()
            );

            statement.setString(
                    parameter++,
                    getDigits(personalPhone.getText())
            );

            statement.setString(
                    parameter++,
                    email.getText().trim()
            );

            statement.setString(
                    parameter++,
                    username.getText().trim()
            );

            if (passwordChanged) {
                statement.setString(
                        parameter++,
                        PasswordHasher.hashPassword(
                                password.getText()
                        )
                );
            }

            statement.setObject(
                    parameter++,
                    getDatabaseRole(),
                    Types.OTHER
            );

            statement.setBigDecimal(
                    parameter++,
                    new BigDecimal(salary.getText().trim())
            );

            statement.setInt(parameter, staffId);
            statement.executeUpdate();
        }
    }

    private void updateRoleData(Connection connection)
            throws SQLException {

        String newRole = getDatabaseRole();

        if ("general_manager".equals(originalRole)) {
            return;
        }

        if (!originalRole.equals(newRole)) {
            removeOldRoleData(connection);
            insertNewRoleData(connection, newRole);
            return;
        }

        if ("cashier".equals(newRole)) {
            updateCashier(connection);
        } else {
            updateSectionManager(connection);
        }
    }

    private void removeOldRoleData(Connection connection)
            throws SQLException {

        if ("section_manager".equals(originalRole)) {
            try (PreparedStatement statement =
                         connection.prepareStatement(
                                 "DELETE FROM " +
                                         "gift_shop.\"manager-section\" " +
                                         "WHERE manager_id = ?"
                         )) {

                statement.setInt(1, staffId);
                statement.executeUpdate();
            }

            try (PreparedStatement statement =
                         connection.prepareStatement(
                                 "DELETE FROM " +
                                         "gift_shop.section_manager " +
                                         "WHERE staff_id = ?"
                         )) {

                statement.setInt(1, staffId);
                statement.executeUpdate();
            }

        } else {
            try (PreparedStatement statement =
                         connection.prepareStatement(
                                 "DELETE FROM gift_shop.cashier " +
                                         "WHERE staff_id = ?"
                         )) {

                statement.setInt(1, staffId);
                statement.executeUpdate();
            }
        }
    }

    private void insertNewRoleData(
            Connection connection,
            String newRole
    ) throws SQLException {

        if ("cashier".equals(newRole)) {
            insertCashier(connection);
        } else {
            insertSectionManager(connection);
        }
    }

    private void updateCashier(Connection connection)
            throws SQLException {

        String sql =
                "UPDATE gift_shop.cashier " +
                        "SET shift_type = ? " +
                        "WHERE staff_id = ?";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setObject(
                    1,
                    choice.getValue().toString(),
                    Types.OTHER
            );

            statement.setInt(2, staffId);
            statement.executeUpdate();
        }
    }

    private void updateSectionManager(Connection connection)
            throws SQLException {

        String sql =
                "UPDATE gift_shop.section_manager " +
                        "SET office_phone_number = ? " +
                        "WHERE staff_id = ?";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(
                    1,
                    getDigits(officePhone.getText())
            );

            statement.setInt(2, staffId);
            statement.executeUpdate();
        }

        updateManagerSection(connection);
    }

    private void insertCashier(Connection connection)
            throws SQLException {

        String sql =
                "INSERT INTO gift_shop.cashier " +
                        "(cashier_id, staff_id, shift_type) " +
                        "VALUES (?, ?, ?)";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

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

    private void insertSectionManager(Connection connection)
            throws SQLException {

        String sql =
                "INSERT INTO gift_shop.section_manager " +
                        "(manager_id, staff_id, " +
                        "office_phone_number) " +
                        "VALUES (?, ?, ?)";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, staffId);
            statement.setInt(2, staffId);

            statement.setString(
                    3,
                    getDigits(officePhone.getText())
            );

            statement.executeUpdate();
        }

        updateManagerSection(connection);
    }

    private void updateManagerSection(Connection connection)
            throws SQLException {

        String deleteSql =
                "DELETE FROM gift_shop.\"manager-section\" " +
                        "WHERE manager_id = ?";

        try (PreparedStatement statement =
                     connection.prepareStatement(deleteSql)) {

            statement.setInt(1, staffId);
            statement.executeUpdate();
        }

        if (choice.getValue() instanceof SectionOption) {
            SectionOption section =
                    (SectionOption) choice.getValue();

            String insertSql =
                    "INSERT INTO " +
                            "gift_shop.\"manager-section\" " +
                            "(section_id, manager_id) " +
                            "VALUES (?, ?)";

            try (PreparedStatement statement =
                         connection.prepareStatement(insertSql)) {

                statement.setInt(
                        1,
                        section.getSectionId()
                );

                statement.setInt(2, staffId);
                statement.executeUpdate();
            }
        }
    }

    private String getDatabaseRole() {
        if (GENERAL_MANAGER.equals(role.getValue())) {
            return "general_manager";
        }

        if (SECTION_MANAGER.equals(role.getValue())) {
            return "section_manager";
        }

        return "cashier";
    }

    private void showDatabaseError(SQLException exception) {
        String message = exception.getMessage() == null
                ? ""
                : exception.getMessage().toLowerCase();

        if (message.contains("username")) {
            usernameWarning.setText(
                    "Username is already used"
            );

        } else if (message.contains("email")) {
            emailWarning.setText(
                    "Email is already used"
            );

        } else if (message.contains(
                "office_phone_number"
        )) {
            officePhoneWarning.setText(
                    "Office phone number is already used"
            );

        } else if (message.contains("phone_number")) {
            personalPhoneWarning.setText(
                    "Phone number is already used"
            );

        } else if (message.contains("sale")
                || message.contains("cashier")) {
            roleWarning.setText(
                    "This cashier has sales, so the role " +
                            "cannot be changed"
            );

        } else {
            roleWarning.setText(
                    "Could not update staff member"
            );
        }

        saveBtn.setDisable(true);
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
        roleWarning.setText("");
    }

    private void closeWindow() {
        Stage stage =
                (Stage) cancelBtn
                        .getScene()
                        .getWindow();

        stage.close();
    }

    private static class SectionOption {

        private final int sectionId;
        private final String code;
        private final String name;

        private SectionOption(
                int sectionId,
                String code,
                String name
        ) {
            this.sectionId = sectionId;
            this.code = code;
            this.name = name;
        }

        private int getSectionId() {
            return sectionId;
        }

        @Override
        public String toString() {
            return code + " - " + name;
        }
    }
}