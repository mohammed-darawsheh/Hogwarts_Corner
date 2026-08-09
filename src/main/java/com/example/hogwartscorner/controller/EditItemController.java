package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.UserSession;
import com.example.hogwartscorner.model.Item;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class EditItemController {

    @FXML
    private Button cancelBtn;

    @FXML
    private TextField costPrice;

    @FXML
    private ChoiceBox<String> itemSection;

    @FXML
    private VBox sectionBox;

    @FXML
    private TextField itemName;

    @FXML
    private ChoiceBox<String> itemSupplier;

    @FXML
    private TextField lowStock;

    @FXML
    private Label lowStockWarning;

    @FXML
    private Label pricesWarning;

    @FXML
    private Button saveBtn;

    @FXML
    private Label saveWarning;

    @FXML
    private TextField sellingPrice;

    @FXML
    private Label supplierWarning;

    private static final String NOT_ASSIGNED = "-Not assigned-";
    private static final BigDecimal MAX_PRICE =
            new BigDecimal("9999999.99");

    private Integer editingItemId;
    private int currentStockQuantity;
    private Runnable onSaveCallback;
    private boolean sectionManager;
    private boolean itemAccessAllowed;
    private Integer managerSectionId;
    private String currentItemState;

    @FXML
    public void initialize() {
        sectionManager = UserSession.isLoggedIn()
                && "section_manager".equals(
                UserSession.getCurrentUser().getRole()
        );
        itemAccessAllowed = !sectionManager;

        setupFieldFormatting();
        setupListeners();

        pricesWarning.setText("");
        lowStockWarning.setText("");
        supplierWarning.setText("");
        saveWarning.setText("");

        saveBtn.setDisable(true);

        saveBtn.setOnAction(event -> handleSave());
        cancelBtn.setOnAction(event -> closeStage());
    }

    public void setItem(Item item) {
        editingItemId = item.getItemId();
        currentStockQuantity = item.getStockQuantity();
        currentItemState = item.getItemState();

        itemName.setText(item.getName());
        costPrice.setText(
                item.getCostPrice().toPlainString()
        );
        sellingPrice.setText(
                item.getSellingPrice().toPlainString()
        );
        lowStock.setText(
                String.valueOf(
                        item.getLowStockThreshold()
                )
        );

        if (sectionManager) {
            configureSectionManagerSection(item.getItemId());
        } else {
            loadSections(item.getSectionCode());
        }

        loadSuppliers(item.getSupplierCode());

        validateAllLive();
    }

    public void setOnSaveCallback(Runnable callback) {
        onSaveCallback = callback;
    }

    private void setupFieldFormatting() {
        itemName.setTextFormatter(
                new TextFormatter<String>(change -> {
                    if (change.getControlNewText().length() <= 50) {
                        return change;
                    }

                    return null;
                })
        );

        costPrice.setTextFormatter(
                createPriceFormatter()
        );

        sellingPrice.setTextFormatter(
                createPriceFormatter()
        );

        lowStock.setTextFormatter(
                new TextFormatter<String>(change -> {
                    if (change.getControlNewText().matches("\\d*")) {
                        return change;
                    }

                    return null;
                })
        );
    }

    private TextFormatter<String> createPriceFormatter() {
        return new TextFormatter<String>(change -> {
            String newText = change.getControlNewText();

            if (newText.matches("\\d*(\\.\\d{0,2})?")) {
                return change;
            }

            return null;
        });
    }

    private void setupListeners() {
        itemName.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        validateAllLive()
        );

        costPrice.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        validateAllLive()
        );

        sellingPrice.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        validateAllLive()
        );

        lowStock.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        validateAllLive()
        );

        itemSection.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        validateAllLive()
        );

        itemSupplier.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        validateAllLive()
        );
    }

    private boolean validateAllLive() {
        String name = getText(itemName);
        String costText = getText(costPrice);
        String sellingText = getText(sellingPrice);
        String lowStockText = getText(lowStock);

        boolean nameIsValid = !name.isEmpty();

        boolean pricesAreValid = validatePrices(
                costText,
                sellingText
        );

        boolean lowStockIsValid =
                validateLowStock(lowStockText);

        supplierWarning.setText("");

        boolean canSave = editingItemId != null
                && nameIsValid
                && pricesAreValid
                && lowStockIsValid
                && itemAccessAllowed;

        String accessMessage =
                "This item does not belong to your section.";

        if (sectionManager && !itemAccessAllowed) {
            saveWarning.setText(accessMessage);
        } else if (accessMessage.equals(saveWarning.getText())) {
            saveWarning.setText("");
        }

        saveBtn.setDisable(!canSave);

        return canSave;
    }

    private boolean validatePrices(
            String costText,
            String sellingText
    ) {
        pricesWarning.setText("");

        if (costText.isEmpty() || sellingText.isEmpty()) {
            return false;
        }

        try {
            BigDecimal cost = new BigDecimal(costText);
            BigDecimal selling = new BigDecimal(sellingText);

            if (cost.compareTo(MAX_PRICE) > 0
                    || selling.compareTo(MAX_PRICE) > 0) {

                pricesWarning.setText(
                        "Prices cannot be greater than 9999999.99."
                );

                return false;
            }

            if (selling.compareTo(cost) < 0) {
                pricesWarning.setText(
                        "Selling price must be greater than or equal to cost price."
                );

                return false;
            }

            return true;

        } catch (NumberFormatException e) {
            pricesWarning.setText("Enter valid prices.");
            return false;
        }
    }

    private boolean validateLowStock(String value) {
        lowStockWarning.setText("");

        if (value.isEmpty()) {
            return false;
        }

        try {
            Integer.parseInt(value);
            return true;

        } catch (NumberFormatException e) {
            lowStockWarning.setText(
                    "Enter a valid low stock threshold."
            );

            return false;
        }
    }

    private void handleSave() {
        saveWarning.setText("");

        if (!validateAllLive()) {
            return;
        }

        updateItem();
    }

    private void updateItem() {
        String name = getText(itemName);
        BigDecimal cost =
                new BigDecimal(getText(costPrice));
        BigDecimal selling =
                new BigDecimal(getText(sellingPrice));
        int lowStockThreshold =
                Integer.parseInt(getText(lowStock));

        String selectedSection = itemSection.getValue();
        String selectedSupplier = itemSupplier.getValue();

        String newState;

        if (sectionManager) {
            newState = currentItemState;
        } else if (hasSelection(selectedSection)) {
            newState = "ACTIVE";
        } else {
            newState = "INACTIVE";
        }

        Connection con = null;

        try {
            con = DBConnection
                    .getInstance()
                    .getConnection();

            con.setAutoCommit(false);

            if (sectionManager) {
                ensureManagerCanAccessItem(con);
            }

            updateItemData(
                    con,
                    name,
                    newState,
                    lowStockThreshold,
                    cost,
                    selling
            );

            if (!sectionManager) {
                replaceSection(
                        con,
                        selectedSection
                );
            }

            replaceSupplier(
                    con,
                    selectedSupplier
            );

            con.commit();
            con.setAutoCommit(true);

            if (onSaveCallback != null) {
                onSaveCallback.run();
            }

            closeStage();

        } catch (SQLException e) {
            rollback(con);

            saveWarning.setText(
                    "The changes could not be saved."
            );

            e.printStackTrace();
        }
    }



    private void updateItemData(
            Connection con,
            String name,
            String state,
            int lowStockThreshold,
            BigDecimal cost,
            BigDecimal selling
    ) throws SQLException {
        String sql =
                "UPDATE gift_shop.item "
                        + "SET name = ?, "
                        + "item_state = CAST(? AS gift_shop.active_state), "
                        + "low_stock_threshold = ?, "
                        + "cost_price = ?, "
                        + "selling_price = ? "
                        + "WHERE item_id = ?";

        try (PreparedStatement ps =
                     con.prepareStatement(sql)) {

            ps.setString(1, name);
            ps.setString(2, state);
            ps.setInt(3, lowStockThreshold);
            ps.setBigDecimal(4, cost);
            ps.setBigDecimal(5, selling);
            ps.setInt(6, editingItemId);

            int updatedRows = ps.executeUpdate();

            if (updatedRows != 1) {
                throw new SQLException(
                        "The selected item was not found."
                );
            }
        }
    }

    private void replaceSection(
            Connection con,
            String sectionCode
    ) throws SQLException {
        String deleteSql =
                "DELETE FROM gift_shop.\"section-item\" "
                        + "WHERE item_id = ?";

        try (PreparedStatement ps =
                     con.prepareStatement(deleteSql)) {

            ps.setInt(1, editingItemId);
            ps.executeUpdate();
        }

        if (!hasSelection(sectionCode)) {
            return;
        }

        Integer sectionId =
                findSectionId(con, sectionCode);

        if (sectionId == null) {
            throw new SQLException(
                    "The selected section was not found."
            );
        }

        String insertSql =
                "INSERT INTO gift_shop.\"section-item\" "
                        + "(section_id, item_id) VALUES (?, ?)";

        try (PreparedStatement ps =
                     con.prepareStatement(insertSql)) {

            ps.setInt(1, sectionId);
            ps.setInt(2, editingItemId);
            ps.executeUpdate();
        }
    }

    private void replaceSupplier(
            Connection con,
            String supplierCode
    ) throws SQLException {
        String deleteSql =
                "DELETE FROM gift_shop.\"item-supplier\" "
                        + "WHERE item_id = ?";

        try (PreparedStatement ps =
                     con.prepareStatement(deleteSql)) {

            ps.setInt(1, editingItemId);
            ps.executeUpdate();
        }

        if (!hasSelection(supplierCode)) {
            return;
        }

        Integer supplierId =
                findSupplierId(con, supplierCode);

        if (supplierId == null) {
            throw new SQLException(
                    "The selected supplier was not found."
            );
        }

        String insertSql =
                "INSERT INTO gift_shop.\"item-supplier\" "
                        + "(supplier_id, item_id) VALUES (?, ?)";

        try (PreparedStatement ps =
                     con.prepareStatement(insertSql)) {

            ps.setInt(1, supplierId);
            ps.setInt(2, editingItemId);
            ps.executeUpdate();
        }
    }

    private Integer findSectionId(
            Connection con,
            String sectionCode
    ) throws SQLException {
        String sql =
                "SELECT section_id "
                        + "FROM gift_shop.\"section\" "
                        + "WHERE code = ?";

        try (PreparedStatement ps =
                     con.prepareStatement(sql)) {

            ps.setString(1, sectionCode);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("section_id");
                }
            }
        }

        return null;
    }

    private Integer findSupplierId(
            Connection con,
            String supplierCode
    ) throws SQLException {
        String sql =
                "SELECT supplier_id "
                        + "FROM gift_shop.supplier "
                        + "WHERE code = ?";

        try (PreparedStatement ps =
                     con.prepareStatement(sql)) {

            ps.setString(1, supplierCode);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("supplier_id");
                }
            }
        }

        return null;
    }

    private void loadSections(String selectedCode) {
        itemSection.getItems().clear();
        itemSection.getItems().add(NOT_ASSIGNED);

        String sql =
                "SELECT code "
                        + "FROM gift_shop.\"section\" "
                        + "ORDER BY code ASC";

        try (Connection con = DBConnection
                .getInstance()
                .getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                itemSection.getItems().add(
                        rs.getString("code").trim()
                );
            }

        } catch (SQLException e) {
            saveWarning.setText(
                    "Sections could not be loaded."
            );

            e.printStackTrace();
        }

        selectValue(itemSection, selectedCode);
    }

    private void configureSectionManagerSection(int itemId) {
        sectionBox.setVisible(false);
        sectionBox.setManaged(false);

        itemAccessAllowed = false;
        managerSectionId = null;
        itemSection.getItems().clear();
        itemSection.setValue(null);

        if (!UserSession.isLoggedIn()) {
            return;
        }

        String sql = "SELECT s.section_id, s.code, "
                + "EXISTS ("
                + "SELECT 1 FROM gift_shop.\"section-item\" si "
                + "WHERE si.section_id = s.section_id AND si.item_id = ?"
                + ") AS owns_item "
                + "FROM gift_shop.\"manager-section\" ms "
                + "JOIN gift_shop.\"section\" s "
                + "ON s.section_id = ms.section_id "
                + "WHERE ms.manager_id = ?";

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, itemId);
            ps.setInt(2, UserSession.getCurrentUser().getStaffId());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    managerSectionId = rs.getInt("section_id");
                    String sectionCode = rs.getString("code").trim();
                    itemAccessAllowed = rs.getBoolean("owns_item");

                    itemSection.getItems().add(sectionCode);
                    itemSection.setValue(sectionCode);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void ensureManagerCanAccessItem(Connection con)
            throws SQLException {
        if (!UserSession.isLoggedIn() || managerSectionId == null) {
            throw new SQLException(
                    "The current manager is not assigned to a section."
            );
        }

        String sql = "SELECT 1 "
                + "FROM gift_shop.\"section-item\" si "
                + "JOIN gift_shop.\"manager-section\" ms "
                + "ON ms.section_id = si.section_id "
                + "WHERE si.item_id = ? AND ms.manager_id = ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, editingItemId);
            ps.setInt(2, UserSession.getCurrentUser().getStaffId());

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException(
                            "The selected item does not belong to the manager's section."
                    );
                }
            }
        }
    }

    private void loadSuppliers(String selectedCode) {
        itemSupplier.getItems().clear();
        itemSupplier.getItems().add(NOT_ASSIGNED);

        String sql =
                "SELECT code "
                        + "FROM gift_shop.supplier "
                        + "ORDER BY code ASC";

        try (Connection con = DBConnection
                .getInstance()
                .getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                itemSupplier.getItems().add(
                        rs.getString("code").trim()
                );
            }

        } catch (SQLException e) {
            saveWarning.setText(
                    "Suppliers could not be loaded."
            );

            e.printStackTrace();
        }

        selectValue(itemSupplier, selectedCode);
    }

    private void selectValue(
            ChoiceBox<String> choiceBox,
            String selectedCode
    ) {
        if (selectedCode != null
                && choiceBox.getItems().contains(
                selectedCode.trim())) {

            choiceBox.setValue(
                    selectedCode.trim()
            );
        } else {
            choiceBox.setValue(NOT_ASSIGNED);
        }
    }

    private String getText(TextField field) {
        if (field.getText() == null) {
            return "";
        }

        return field.getText().trim();
    }

    private boolean hasSelection(String value) {
        return value != null
                && !NOT_ASSIGNED.equals(value);
    }

    private void rollback(Connection con) {
        if (con == null) {
            return;
        }

        try {
            con.rollback();
            con.setAutoCommit(true);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void closeStage() {
        Stage stage =
                (Stage) cancelBtn
                        .getScene()
                        .getWindow();

        stage.close();
    }
}