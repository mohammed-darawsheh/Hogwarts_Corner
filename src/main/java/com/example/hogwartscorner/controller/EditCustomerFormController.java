package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.model.Customer;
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
import java.util.function.Consumer;

public class EditCustomerFormController {

    @FXML
    private Button cancelBtn;

    @FXML
    private TextField firstName;

    @FXML
    private Label formTitle;

    @FXML
    private TextField lastName;

    @FXML
    private TextField phoneNumber;

    @FXML
    private Label phoneWarning;

    @FXML
    private Button saveBtn;

    private int customerId = -1;
    private int loyaltyPoints;
    private int pastSales;
    private boolean createMode;
    private boolean loading;
    private boolean formattingPhone;
    private Runnable onSaveCallback;
    private Consumer<Customer> onCustomerSaved;

    @FXML
    public void initialize() {
        phoneWarning.setText("");
        saveBtn.setDisable(true);

        setupTextFormatters();
        setupListeners();

        cancelBtn.setOnAction(event -> closeWindow());
        saveBtn.setOnAction(event -> handleSave());
    }

    public void setCustomer(int customerId) {
        this.createMode = false;
        this.customerId = customerId;
        formTitle.setText("Edit Customer");
        loadCustomerData();
    }

    public void setCreateMode() {
        createMode = true;
        customerId = -1;
        loyaltyPoints = 0;
        pastSales = 0;
        formTitle.setText("Register Customer");
        firstName.clear();
        lastName.clear();
        phoneNumber.clear();
        phoneWarning.setText("");
        validateForm();
    }

    public void setOnSaveCallback(Runnable callback) {
        this.onSaveCallback = callback;
    }

    public void setOnCustomerSaved(
            Consumer<Customer> callback
    ) {
        this.onCustomerSaved = callback;
    }

    private void setupTextFormatters() {
        firstName.setTextFormatter(
                createMaximumLengthFormatter(50)
        );

        lastName.setTextFormatter(
                createMaximumLengthFormatter(50)
        );

        phoneNumber.setTextFormatter(
                new TextFormatter<String>(change -> {
                    String digits = change.getControlNewText()
                            .replaceAll("\\D", "");

                    return digits.length() <= 10
                            ? change
                            : null;
                })
        );
    }

    private TextFormatter<String> createMaximumLengthFormatter(
            int maximumLength
    ) {
        return new TextFormatter<>(change ->
                change.getControlNewText().length() <= maximumLength
                        ? change
                        : null
        );
    }

    private void setupListeners() {
        firstName.textProperty().addListener(
                (observable, oldValue, newValue) -> validateForm()
        );

        lastName.textProperty().addListener(
                (observable, oldValue, newValue) -> validateForm()
        );

        phoneNumber.textProperty().addListener(
                (observable, oldValue, newValue) -> {
                    formatPhoneField(newValue);
                    validateForm();
                }
        );
    }

    private void loadCustomerData() {
        String sql =
                "SELECT c.first_name, c.last_name, c.phone_number, " +
                        "c.loyalty_points_balance, " +
                        "COUNT(cs.sale_id) AS past_sales " +
                        "FROM gift_shop.customer c " +
                        "LEFT JOIN gift_shop.\"customer-sale\" cs " +
                        "ON cs.customer_id = c.customer_id " +
                        "WHERE c.customer_id = ? " +
                        "GROUP BY c.customer_id, c.first_name, " +
                        "c.last_name, c.phone_number, " +
                        "c.loyalty_points_balance";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, customerId);

                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        phoneWarning.setText(
                                "Customer was not found"
                        );
                        saveBtn.setDisable(true);
                        return;
                    }

                    loading = true;

                    firstName.setText(
                            result.getString("first_name")
                    );
                    lastName.setText(
                            result.getString("last_name")
                    );
                    phoneNumber.setText(
                            result.getString("phone_number")
                    );
                    loyaltyPoints = result.getInt(
                            "loyalty_points_balance"
                    );
                    pastSales = result.getInt("past_sales");

                    loading = false;
                    validateForm();
                }
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
            phoneWarning.setText(
                    "Could not load customer data"
            );
            saveBtn.setDisable(true);
        }
    }

    private void validateForm() {
        if (loading || (!createMode && customerId < 0)) {
            saveBtn.setDisable(true);
            return;
        }

        boolean firstNameValid =
                !firstName.getText().trim().isEmpty();

        boolean lastNameValid =
                !lastName.getText().trim().isEmpty();

        String phone = getRawPhoneNumber();
        boolean phoneValid = false;

        if (phone.length() != 10) {
            phoneWarning.setText(
                    phone.isEmpty()
                            ? ""
                            : "Phone number must be exactly 10 digits"
            );
        } else {
            Boolean phoneUsed = isPhoneUsed(phone);

            if (phoneUsed == null) {
                phoneWarning.setText(
                        "Could not validate phone number"
                );
            } else if (phoneUsed) {
                phoneWarning.setText(
                        "Phone number is already used"
                );
            } else {
                phoneWarning.setText("");
                phoneValid = true;
            }
        }

        saveBtn.setDisable(
                !(firstNameValid && lastNameValid && phoneValid)
        );
    }

    private void formatPhoneField(String value) {
        if (formattingPhone) {
            return;
        }

        String digits = value == null
                ? ""
                : value.replaceAll("\\D", "");

        if (digits.length() > 10) {
            digits = digits.substring(0, 10);
        }

        String formatted = formatPhoneForDisplay(digits);

        if (!formatted.equals(value)) {
            formattingPhone = true;
            phoneNumber.setText(formatted);
            phoneNumber.positionCaret(formatted.length());
            formattingPhone = false;
        }
    }

    private String getRawPhoneNumber() {
        return phoneNumber.getText() == null
                ? ""
                : phoneNumber.getText().replaceAll("\\D", "");
    }

    private String formatPhoneForDisplay(String digits) {
        if (digits.length() <= 3) {
            return digits;
        }

        if (digits.length() <= 6) {
            return digits.substring(0, 3) + "-"
                    + digits.substring(3);
        }

        return digits.substring(0, 3) + "-"
                + digits.substring(3, 6) + "-"
                + digits.substring(6);
    }

    private Boolean isPhoneUsed(String phone) {
        String sql = createMode
                ? "SELECT 1 FROM gift_shop.customer "
                  + "WHERE phone_number = ?"
                : "SELECT 1 FROM gift_shop.customer "
                  + "WHERE phone_number = ? AND customer_id <> ?";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, phone);

                if (!createMode) {
                    statement.setInt(2, customerId);
                }

                try (ResultSet result = statement.executeQuery()) {
                    return result.next();
                }
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
            return null;
        }
    }

    private void handleSave() {
        validateForm();

        if (saveBtn.isDisabled()) {
            return;
        }

        String phone = getRawPhoneNumber();
        Boolean phoneUsed = isPhoneUsed(phone);

        if (phoneUsed == null) {
            phoneWarning.setText(
                    "Could not validate phone number"
            );
            saveBtn.setDisable(true);
            return;
        }

        if (phoneUsed) {
            phoneWarning.setText(
                    "Phone number is already used"
            );
            saveBtn.setDisable(true);
            return;
        }

        try {
            if (createMode) {
                customerId = insertCustomer(phone);
            } else {
                updateCustomer(phone);
            }

        } catch (SQLException exception) {
            exception.printStackTrace();

            if ("23505".equals(exception.getSQLState())) {
                phoneWarning.setText(
                        "Phone number is already used"
                );
            } else {
                phoneWarning.setText(
                        createMode
                                ? "Could not register customer"
                                : "Could not save customer changes"
                );
            }

            saveBtn.setDisable(true);
            return;
        }

        Customer savedCustomer = new Customer(
                customerId,
                firstName.getText().trim() + " "
                        + lastName.getText().trim(),
                phone,
                loyaltyPoints,
                pastSales
        );

        if (onSaveCallback != null) {
            onSaveCallback.run();
        }

        if (onCustomerSaved != null) {
            onCustomerSaved.accept(savedCustomer);
        }

        closeWindow();
    }

    private int insertCustomer(String phone) throws SQLException {
        String sql =
                "INSERT INTO gift_shop.customer " +
                        "(first_name, last_name, phone_number) " +
                        "VALUES (?, ?, ?) RETURNING customer_id";

        Connection connection =
                DBConnection.getInstance().getConnection();

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, firstName.getText().trim());
            statement.setString(2, lastName.getText().trim());
            statement.setString(3, phone);

            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt("customer_id");
            }
        }
    }

    private void updateCustomer(String phone) throws SQLException {
        String sql =
                "UPDATE gift_shop.customer " +
                        "SET first_name = ?, last_name = ?, " +
                        "phone_number = ? " +
                        "WHERE customer_id = ?";

        Connection connection =
                DBConnection.getInstance().getConnection();

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, firstName.getText().trim());
            statement.setString(2, lastName.getText().trim());
            statement.setString(3, phone);
            statement.setInt(4, customerId);

            int updatedRows = statement.executeUpdate();

            if (updatedRows == 0) {
                throw new SQLException("Customer was not found");
            }
        }
    }

    private void closeWindow() {
        Stage stage = (Stage) cancelBtn.getScene().getWindow();
        stage.close();
    }
}