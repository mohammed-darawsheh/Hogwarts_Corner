package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.UserSession;
import com.example.hogwartscorner.model.MovementItem;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

public class RecordMovementController {

    @FXML
    private TableColumn<MovementItem, String> NameCol;

    @FXML
    private TableColumn<MovementItem, String> SKUcol;

    @FXML
    private Button cancelBtn;

    @FXML
    private TableView<MovementItem> itemsTable;

    @FXML
    private Label name;

    @FXML
    private Label newStock;

    @FXML
    private TextField note;

    @FXML
    private Label oldStock;

    @FXML
    private Spinner<Integer> quantity;

    @FXML
    private Button saveBtn;

    @FXML
    private TextField searchBar;

    @FXML
    private Label sku;

    @FXML
    private ChoiceBox<String> type;

    private final ObservableList<MovementItem> allItems = FXCollections.observableArrayList();
    private FilteredList<MovementItem> filteredItems;
    private MovementItem selectedItem;
    private Runnable onSaveCallback;

    @FXML
    public void initialize() {
        setupTable();
        setupQuantitySpinner();
        setupNoteField();

        type.getItems().setAll("Stock in", "Stock out");

        filteredItems = new FilteredList<MovementItem>(allItems, item -> true);
        itemsTable.setItems(filteredItems);

        clearSelectedItem();
        saveBtn.setDisable(true);

        searchBar.textProperty().addListener((observable, oldValue, newValue) -> applySearch(newValue));
        itemsTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> selectItem(newValue)
        );
        type.valueProperty().addListener((observable, oldValue, newValue) -> updatePreviewAndSaveButton());

        saveBtn.setOnAction(event -> saveMovement());
        cancelBtn.setOnAction(event -> closeWindow());

        loadItems();
    }

    public void setOnSaveCallback(Runnable callback) {
        this.onSaveCallback = callback;
    }

    private void setupTable() {
        SKUcol.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getFormattedSku())
        );
        NameCol.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getName())
        );
    }

    private void setupQuantitySpinner() {
        SpinnerValueFactory.IntegerSpinnerValueFactory valueFactory =
                new SpinnerValueFactory.IntegerSpinnerValueFactory(
                        0,
                        Integer.MAX_VALUE,
                        0
                );

        quantity.setValueFactory(valueFactory);
        quantity.setEditable(true);

        quantity.getEditor().setTextFormatter(new TextFormatter<String>(change -> {
            String newText = change.getControlNewText();
            if (newText.matches("\\d{0,10}")) {
                return change;
            }
            return null;
        }));

        quantity.valueProperty().addListener(
                (observable, oldValue, newValue) -> updatePreviewAndSaveButton()
        );
        quantity.getEditor().textProperty().addListener(
                (observable, oldValue, newValue) -> updatePreviewAndSaveButton()
        );
    }

    private void setupNoteField() {
        note.setTextFormatter(new TextFormatter<String>(change -> {
            if (change.getControlNewText().length() <= 200) {
                return change;
            }
            return null;
        }));
    }

    private void loadItems() {
        allItems.clear();

        if (!UserSession.isLoggedIn()) {
            showFormError("No staff member is currently logged in.");
            return;
        }

        String role = UserSession.getCurrentUser().getRole();
        String sql;

        if ("section_manager".equals(role)) {
            sql = "SELECT i.item_id, i.sku, i.name, i.stock_quantity, "
                    + "EXISTS (SELECT 1 FROM gift_shop.\"item-supplier\" isp "
                    + "WHERE isp.item_id = i.item_id) AS has_supplier "
                    + "FROM gift_shop.item i "
                    + "JOIN gift_shop.\"section-item\" si ON si.item_id = i.item_id "
                    + "JOIN gift_shop.\"manager-section\" ms ON ms.section_id = si.section_id "
                    + "WHERE ms.manager_id = ? "
                    + "ORDER BY LOWER(i.name), i.sku";
        } else if ("general_manager".equals(role)) {
            sql = "SELECT i.item_id, i.sku, i.name, i.stock_quantity, "
                    + "EXISTS (SELECT 1 FROM gift_shop.\"item-supplier\" isp "
                    + "WHERE isp.item_id = i.item_id) AS has_supplier "
                    + "FROM gift_shop.item i "
                    + "ORDER BY LOWER(i.name), i.sku";
        } else {
            showFormError("You do not have permission to record stock movements.");
            return;
        }

        try {
            Connection con = DBConnection.getInstance().getConnection();

            try (PreparedStatement ps = con.prepareStatement(sql)) {
                if ("section_manager".equals(role)) {
                    ps.setInt(1, UserSession.getCurrentUser().getStaffId());
                }

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        allItems.add(new MovementItem(
                                rs.getInt("item_id"),
                                rs.getString("sku"),
                                rs.getString("name"),
                                rs.getInt("stock_quantity"),
                                rs.getBoolean("has_supplier")
                        ));
                    }
                }
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
            showFormError("Could not load the items from the database.");
        }
    }

    private void applySearch(String searchText) {
        final String text = searchText == null ? "" : searchText.trim().toLowerCase();
        final String normalizedSku = normalizeSku(text);

        filteredItems.setPredicate(item -> {
            if (text.isEmpty()) {
                return true;
            }

            return item.getName().toLowerCase().contains(text)
                    || normalizeSku(item.getSku()).contains(normalizedSku);
        });
    }

    private String normalizeSku(String value) {
        return value == null
                ? ""
                : value.replaceAll("[^A-Za-z0-9]", "").toLowerCase();
    }

    private void selectItem(MovementItem item) {
        selectedItem = item;

        if (item == null) {
            clearSelectedItem();
        } else {
            name.setText(item.getName());
            sku.setText(item.getFormattedSku());
            oldStock.setText(String.valueOf(item.getStockQuantity()));
        }

        updatePreviewAndSaveButton();
    }

    private void clearSelectedItem() {
        selectedItem = null;
        name.setText("-");
        sku.setText("-");
        oldStock.setText("-");
        newStock.setText("-");
        newStock.setTextFill(Color.web("#f7efe0"));
    }

    private void updatePreviewAndSaveButton() {
        int enteredQuantity = getEnteredQuantity();
        String selectedType = type.getValue();
        boolean supplierMissing = selectedItem != null
                && "Stock in".equals(selectedType)
                && !selectedItem.hasSupplier();

        boolean valid = selectedItem != null
                && selectedType != null
                && enteredQuantity > 0;

        if (selectedItem == null) {
            newStock.setText("-");
            valid = false;
        } else if (supplierMissing) {
            newStock.setText("Must have supplier for Stock in");
            newStock.setTextFill(Color.web("#ff6b6b"));
            valid = false;
        } else if (selectedType == null || enteredQuantity <= 0) {
            newStock.setText(String.valueOf(selectedItem.getStockQuantity()));
        } else {
            long result = selectedItem.getStockQuantity();

            if ("Stock in".equals(selectedType)) {
                result += enteredQuantity;
            } else {
                result -= enteredQuantity;
            }

            if (result < 0) {
                newStock.setText("Not enough stock");
                newStock.setTextFill(Color.web("#ff6b6b"));
                valid = false;
            } else if (result > Integer.MAX_VALUE) {
                newStock.setText("Quantity is too large");
                newStock.setTextFill(Color.web("#ff6b6b"));
                valid = false;
            } else {
                newStock.setText(String.valueOf(result));
                newStock.setTextFill(Color.web("#f7efe0"));
            }
        }

        if (!supplierMissing
                && (selectedItem == null
                || selectedType == null
                || enteredQuantity <= 0)) {
            newStock.setTextFill(Color.web("#f7efe0"));
        }

        saveBtn.setDisable(!valid);
    }

    private int getEnteredQuantity() {
        String value = quantity.getEditor().getText();

        if (value == null || value.trim().isEmpty()) {
            return 0;
        }

        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    @FXML
    private void saveMovement() {
        int enteredQuantity = getEnteredQuantity();
        String selectedType = type.getValue();

        if (selectedItem == null || selectedType == null || enteredQuantity <= 0) {
            showFormError("Choose an item, type and quantity greater than zero.");
            return;
        }

        if (!UserSession.isLoggedIn()) {
            showFormError("Your session has ended. Please log in again.");
            return;
        }

        Connection con = null;
        boolean oldAutoCommit = true;

        try {
            con = DBConnection.getInstance().getConnection();
            oldAutoCommit = con.getAutoCommit();
            con.setAutoCommit(false);

            LockedItem lockedItem = lockSelectedItem(con);

            if (lockedItem == null) {
                throw new MovementValidationException(
                        "The item was not found, or you are not allowed to change its stock."
                );
            }

            if ("Stock in".equals(selectedType) && !lockedItem.hasSupplier) {
                throw new MovementValidationException(
                        "This item must have a supplier before recording Stock in."
                );
            }

            long calculatedStock = "Stock in".equals(selectedType)
                    ? (long) lockedItem.stockQuantity + enteredQuantity
                    : (long) lockedItem.stockQuantity - enteredQuantity;

            if (calculatedStock < 0) {
                throw new MovementValidationException(
                        "The Stock out quantity cannot be greater than the current stock."
                );
            }

            if (calculatedStock > Integer.MAX_VALUE) {
                throw new MovementValidationException("The resulting stock quantity is too large.");
            }

            updateItemStock(con, selectedItem.getItemId(), (int) calculatedStock);
            insertInventoryTransaction(
                    con,
                    selectedItem.getItemId(),
                    selectedType,
                    enteredQuantity,
                    note.getText()
            );

            con.commit();

            if (onSaveCallback != null) {
                onSaveCallback.run();
            }

            closeWindow();

        } catch (MovementValidationException exception) {
            rollback(con);
            showFormError(exception.getMessage());
        } catch (SQLException exception) {
            rollback(con);
            exception.printStackTrace();
            showFormError("Could not save the inventory movement.");
        } finally {
            restoreAutoCommit(con, oldAutoCommit);
        }
    }

    private LockedItem lockSelectedItem(Connection con) throws SQLException {
        String role = UserSession.getCurrentUser().getRole();
        String sql;

        if ("section_manager".equals(role)) {
            sql = "SELECT i.stock_quantity, "
                    + "EXISTS (SELECT 1 FROM gift_shop.\"item-supplier\" isp "
                    + "WHERE isp.item_id = i.item_id) AS has_supplier "
                    + "FROM gift_shop.item i "
                    + "JOIN gift_shop.\"section-item\" si ON si.item_id = i.item_id "
                    + "JOIN gift_shop.\"manager-section\" ms ON ms.section_id = si.section_id "
                    + "WHERE i.item_id = ? AND ms.manager_id = ? "
                    + "FOR UPDATE OF i";
        } else if ("general_manager".equals(role)) {
            sql = "SELECT i.stock_quantity, "
                    + "EXISTS (SELECT 1 FROM gift_shop.\"item-supplier\" isp "
                    + "WHERE isp.item_id = i.item_id) AS has_supplier "
                    + "FROM gift_shop.item i "
                    + "WHERE i.item_id = ? "
                    + "FOR UPDATE OF i";
        } else {
            return null;
        }

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, selectedItem.getItemId());

            if ("section_manager".equals(role)) {
                ps.setInt(2, UserSession.getCurrentUser().getStaffId());
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                return new LockedItem(
                        rs.getInt("stock_quantity"),
                        rs.getBoolean("has_supplier")
                );
            }
        }
    }

    private void updateItemStock(Connection con, int itemId, int newQuantity)
            throws SQLException {
        String sql = "UPDATE gift_shop.item SET stock_quantity = ? WHERE item_id = ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, newQuantity);
            ps.setInt(2, itemId);

            if (ps.executeUpdate() != 1) {
                throw new SQLException("The selected item could not be updated.");
            }
        }
    }

    private void insertInventoryTransaction(
            Connection con,
            int itemId,
            String movementType,
            int movementQuantity,
            String movementNote
    ) throws SQLException {
        String sql = "INSERT INTO gift_shop.inventory_transaction "
                + "(note, quantity_changed, staff_id, \"type\", item_id) "
                + "VALUES (?, ?, ?, CAST(? AS gift_shop.transaction_type), ?)";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            String cleanNote = movementNote == null ? "" : movementNote.trim();

            if (cleanNote.isEmpty()) {
                ps.setNull(1, Types.VARCHAR);
            } else {
                ps.setString(1, cleanNote);
            }

            ps.setInt(2, movementQuantity);
            ps.setInt(3, UserSession.getCurrentUser().getStaffId());
            ps.setString(4, movementType);
            ps.setInt(5, itemId);
            ps.executeUpdate();
        }
    }

    private void rollback(Connection con) {
        if (con == null) {
            return;
        }

        try {
            con.rollback();
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
    }

    private void restoreAutoCommit(Connection con, boolean oldAutoCommit) {
        if (con == null) {
            return;
        }

        try {
            con.setAutoCommit(oldAutoCommit);
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
    }

    private void closeWindow() {
        Stage stage = (Stage) cancelBtn.getScene().getWindow();
        stage.close();
    }

    private void showFormError(String message) {
        newStock.setText(message);
        newStock.setTextFill(Color.web("#ff6b6b"));
    }

    private static class LockedItem {
        private final int stockQuantity;
        private final boolean hasSupplier;

        private LockedItem(int stockQuantity, boolean hasSupplier) {
            this.stockQuantity = stockQuantity;
            this.hasSupplier = hasSupplier;
        }
    }

    private static class MovementValidationException extends Exception {
        private MovementValidationException(String message) {
            super(message);
        }
    }
}
