package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.UserSession;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class ItemFormController {

    @FXML
    private Button cancelBtn;

    @FXML
    private TextField costPrice;

    @FXML
    private Label headerLabel;

    @FXML
    private TextField initialStock;

    @FXML
    private GridPane initialStockBox;

    @FXML
    private TextField itemName;

    @FXML
    private ChoiceBox<String> itemSection;

    @FXML
    private CheckBox itemState;

    @FXML
    private ChoiceBox<String> itemSupplier;

    @FXML
    private TextField lowStock;

    @FXML
    private Label pricesWarning;

    @FXML
    private Button saveBtn;

    @FXML
    private VBox sectionBox;

    @FXML
    private Label sectionWarning;

    @FXML
    private TextField sellingPrice;

    @FXML
    private Label supplierWarning;

    private static final String NOT_ASSIGNED = "-Not assigned-";
    private static final BigDecimal MAX_PRICE = new BigDecimal("9999999.99");

    private Integer editingItemId = null;
    private int editingStockQuantity = 0;
    private Runnable onSaveCallback;
    private boolean sectionManager;
    private Integer managerSectionId;
    private String managerSectionCode;

    @FXML
    public void initialize() {
        sectionManager = UserSession.isLoggedIn()
                && "section_manager".equals(
                UserSession.getCurrentUser().getRole()
        );

        setupFieldFormatting();
        setupListeners();

        pricesWarning.setText("");
        sectionWarning.setText("");
        supplierWarning.setText("");

        saveBtn.setDisable(true);

        cancelBtn.setOnAction(event -> closeStage());
        saveBtn.setOnAction(event -> handleSave());
    }

    public void setOnSaveCallback(Runnable callback) {
        this.onSaveCallback = callback;
    }



    public void setAddMode() {
        editingItemId = null;
        editingStockQuantity = 0;

        headerLabel.setText("New Item");

        initialStockBox.setVisible(true);
        initialStockBox.setManaged(true);

        itemState.setVisible(true);
        itemState.setManaged(true);

        if (sectionManager) {
            configureSectionManagerSection();
        } else {
            loadSections(null);
        }

        loadSuppliers(null);
        validateAllLive();
    }

    public void setEditMode(
            int itemId,
            String name,
            BigDecimal cost,
            BigDecimal selling,
            int lowStockThreshold,
            int stockQuantity,
            String sectionCode,
            String supplierCode
    ) {
        editingItemId = itemId;
        editingStockQuantity = stockQuantity;

        headerLabel.setText("Edit Item");

        itemName.setText(name);
        costPrice.setText(cost.toPlainString());
        sellingPrice.setText(selling.toPlainString());
        lowStock.setText(String.valueOf(lowStockThreshold));

        if (sectionManager) {
            configureSectionManagerSection();
        } else {
            loadSections(sectionCode);
        }

        loadSuppliers(supplierCode);

        initialStockBox.setVisible(false);
        initialStockBox.setManaged(false);

        itemState.setVisible(false);
        itemState.setManaged(false);

        validateAllLive();
    }



    private void setupFieldFormatting() {
        itemName.setTextFormatter(new TextFormatter<String>(change -> {
            if (change.getControlNewText().length() <= 50) {
                return change;
            }
            return null;
        }));

        costPrice.setTextFormatter(createPriceFormatter());
        sellingPrice.setTextFormatter(createPriceFormatter());
        lowStock.setTextFormatter(createIntegerFormatter());
        initialStock.setTextFormatter(createIntegerFormatter());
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

    private TextFormatter<String> createIntegerFormatter() {
        return new TextFormatter<String>(change -> {
            if (change.getControlNewText().matches("\\d*")) {
                return change;
            }
            return null;
        });
    }

    private void setupListeners() {
        itemName.textProperty().addListener((obs, oldVal, newVal) -> validateAllLive());
        costPrice.textProperty().addListener((obs, oldVal, newVal) -> validateAllLive());
        sellingPrice.textProperty().addListener((obs, oldVal, newVal) -> validateAllLive());
        lowStock.textProperty().addListener((obs, oldVal, newVal) -> validateAllLive());
        initialStock.textProperty().addListener((obs, oldVal, newVal) -> validateAllLive());

        itemSection.valueProperty().addListener((obs, oldVal, newVal) -> validateAllLive());
        itemSupplier.valueProperty().addListener((obs, oldVal, newVal) -> validateAllLive());
        itemState.selectedProperty().addListener((obs, oldVal, newVal) -> validateAllLive());
    }



    private void validateAllLive() {
        String name = getTrimmedText(itemName);
        String costText = getTrimmedText(costPrice);
        String sellingText = getTrimmedText(sellingPrice);
        String lowStockText = getTrimmedText(lowStock);
        String initialStockText = getTrimmedText(initialStock);

        boolean isNameValid = !name.isEmpty();
        boolean arePricesValid = validatePrices(costText, sellingText);
        boolean isLowStockValid = isValidInteger(lowStockText);

        // Initial stock is optional in Add Mode. Empty means zero.
        boolean isInitialStockValid = initialStockText.isEmpty()
                || isValidInteger(initialStockText);

        int stockQuantity;
        if (editingItemId == null) {
            stockQuantity = parseOptionalInteger(initialStockText);
        } else {
            stockQuantity = editingStockQuantity;
        }

        boolean hasSection = hasSelection(itemSection.getValue());
        boolean hasSupplier = hasSelection(itemSupplier.getValue());


        boolean sectionIsRequired = sectionManager
                || (editingItemId == null && itemState.isSelected());
        boolean supplierIsRequired = isInitialStockValid && stockQuantity > 0;

        if (sectionIsRequired && !hasSection) {
            sectionWarning.setText("An active item must belong to a section.");
        } else {
            sectionWarning.setText("");
        }

        if (supplierIsRequired && !hasSupplier) {
            supplierWarning.setText("An item with stock must have a supplier.");
        } else {
            supplierWarning.setText("");
        }

        boolean sectionIsValid = !sectionIsRequired || hasSection;
        boolean supplierIsValid = !supplierIsRequired || hasSupplier;

        boolean canSave = isNameValid
                && arePricesValid
                && isLowStockValid
                && isInitialStockValid
                && sectionIsValid
                && supplierIsValid
                && (!sectionManager || managerSectionId != null);

        saveBtn.setDisable(!canSave);
    }

    private boolean validatePrices(String costText, String sellingText) {
        pricesWarning.setText("");

        if (costText.isEmpty() || sellingText.isEmpty()) {
            return false;
        }

        try {
            BigDecimal cost = new BigDecimal(costText);
            BigDecimal selling = new BigDecimal(sellingText);

            if (cost.compareTo(MAX_PRICE) > 0 || selling.compareTo(MAX_PRICE) > 0) {
                pricesWarning.setText("Prices cannot be greater than 9999999.99.");
                return false;
            }

            if (selling.compareTo(cost) < 0) {
                pricesWarning.setText("Selling price must be greater than or equal to cost price.");
                return false;
            }

            return true;
        } catch (NumberFormatException exception) {
            pricesWarning.setText("Enter valid prices.");
            return false;
        }
    }

    private boolean isValidInteger(String value) {
        if (value.isEmpty()) {
            return false;
        }

        try {
            Integer.parseInt(value);
            return true;
        } catch (NumberFormatException exception) {
            return false;
        }
    }



    private void handleSave() {
        if (sectionManager && managerSectionId == null) {
            return;
        }

        if (editingItemId == null) {
            addNewItem();
        } else {
            updateItem();
        }
    }



    private void addNewItem() {
        String name = getTrimmedText(itemName);
        BigDecimal cost = new BigDecimal(getTrimmedText(costPrice));
        BigDecimal selling = new BigDecimal(getTrimmedText(sellingPrice));
        int lowStockThreshold = Integer.parseInt(getTrimmedText(lowStock));
        int stockQuantity = parseOptionalInteger(getTrimmedText(initialStock));

        String selectedSection = itemSection.getValue();
        String selectedSupplier = itemSupplier.getValue();
        String state = itemState.isSelected() ? "ACTIVE" : "INACTIVE";

        Connection con = null;

        try {
            con = DBConnection.getInstance().getConnection();
            con.setAutoCommit(false);

            Integer forcedSectionId = null;

            if (sectionManager) {
                forcedSectionId = findManagerSectionId(con);

                if (forcedSectionId == null) {
                    throw new SQLException(
                            "The current manager is not assigned to a section."
                    );
                }
            }

            String sku = generateSku(con);
            int newItemId = insertItem(
                    con,
                    sku,
                    name,
                    state,
                    stockQuantity,
                    lowStockThreshold,
                    cost,
                    selling
            );

            if (sectionManager) {
                insertSectionRelation(con, newItemId, forcedSectionId);
            } else if (hasSelection(selectedSection)) {
                insertSectionRelation(con, newItemId, selectedSection);
            }

            if (hasSelection(selectedSupplier)) {
                insertSupplierRelation(con, newItemId, selectedSupplier);
            }

            if (stockQuantity > 0) {
                insertInitialStockTransaction(con, newItemId, stockQuantity);
            }

            con.commit();
            con.setAutoCommit(true);
            finishSuccessfulSave();

        } catch (SQLException exception) {
            rollbackTransaction(con);
            exception.printStackTrace();
        }
    }

    private void insertInitialStockTransaction(
            Connection con,
            int itemId,
            int stockQuantity
    ) throws SQLException {
        if (!UserSession.isLoggedIn()) {
            throw new SQLException("No staff member is currently logged in.");
        }

        String sql = "INSERT INTO gift_shop.inventory_transaction "
                + "(note, quantity_changed, staff_id, \"type\", item_id) "
                + "VALUES (?, ?, ?, CAST(? AS gift_shop.transaction_type), ?)";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, "Initial stock");
            ps.setInt(2, stockQuantity);
            ps.setInt(3, UserSession.getCurrentUser().getStaffId());
            ps.setString(4, "Stock in");
            ps.setInt(5, itemId);
            ps.executeUpdate();
        }
    }

    private int insertItem(
            Connection con,
            String sku,
            String name,
            String state,
            int stockQuantity,
            int lowStockThreshold,
            BigDecimal cost,
            BigDecimal selling
    ) throws SQLException {
        String sql = "INSERT INTO gift_shop.item "
                + "(sku, name, item_state, stock_quantity, low_stock_threshold, cost_price, selling_price) "
                + "VALUES (?, ?, CAST(? AS gift_shop.active_state), ?, ?, ?, ?) "
                + "RETURNING item_id";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, sku);
            ps.setString(2, name);
            ps.setString(3, state);
            ps.setInt(4, stockQuantity);
            ps.setInt(5, lowStockThreshold);
            ps.setBigDecimal(6, cost);
            ps.setBigDecimal(7, selling);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("The item could not be created.");
                }
                return rs.getInt("item_id");
            }
        }
    }



    private void updateItem() {
        String name = getTrimmedText(itemName);
        BigDecimal cost = new BigDecimal(getTrimmedText(costPrice));
        BigDecimal selling = new BigDecimal(getTrimmedText(sellingPrice));
        int lowStockThreshold = Integer.parseInt(getTrimmedText(lowStock));

        String selectedSection = itemSection.getValue();
        String selectedSupplier = itemSupplier.getValue();

        // No section means Inactive. Choosing a section means Active.
        String newState = hasSelection(selectedSection) ? "ACTIVE" : "INACTIVE";

        Connection con = null;

        try {
            con = DBConnection.getInstance().getConnection();
            con.setAutoCommit(false);

            if (sectionManager) {
                ensureManagerCanAccessItem(con, editingItemId);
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
                replaceSectionRelation(con, selectedSection);
            }

            replaceSupplierRelation(con, selectedSupplier);

            con.commit();
            con.setAutoCommit(true);
            finishSuccessfulSave();

        } catch (SQLException exception) {
            rollbackTransaction(con);
            exception.printStackTrace();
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

        String sql = "UPDATE gift_shop.item "
                + "SET name = ?, item_state = CAST(? AS gift_shop.active_state), "
                + "low_stock_threshold = ?, cost_price = ?, selling_price = ? "
                + "WHERE item_id = ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, state);
            ps.setInt(3, lowStockThreshold);
            ps.setBigDecimal(4, cost);
            ps.setBigDecimal(5, selling);
            ps.setInt(6, editingItemId);

            if (ps.executeUpdate() != 1) {
                throw new SQLException("The selected item was not found.");
            }
        }
    }

    private void replaceSectionRelation(Connection con, String sectionCode) throws SQLException {
        String deleteSql = "DELETE FROM gift_shop.\"section-item\" WHERE item_id = ?";

        try (PreparedStatement ps = con.prepareStatement(deleteSql)) {
            ps.setInt(1, editingItemId);
            ps.executeUpdate();
        }

        if (hasSelection(sectionCode)) {
            insertSectionRelation(con, editingItemId, sectionCode);
        }
    }

    private void replaceSupplierRelation(Connection con, String supplierCode) throws SQLException {
        String deleteSql = "DELETE FROM gift_shop.\"item-supplier\" WHERE item_id = ?";

        try (PreparedStatement ps = con.prepareStatement(deleteSql)) {
            ps.setInt(1, editingItemId);
            ps.executeUpdate();
        }

        if (hasSelection(supplierCode)) {
            insertSupplierRelation(con, editingItemId, supplierCode);
        }
    }



    private void insertSectionRelation(Connection con, int itemId, String sectionCode)
            throws SQLException {
        Integer sectionId = findSectionId(con, sectionCode);

        if (sectionId == null) {
            throw new SQLException("The selected section was not found.");
        }

        String sql = "INSERT INTO gift_shop.\"section-item\" (section_id, item_id) VALUES (?, ?)";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sectionId);
            ps.setInt(2, itemId);
            ps.executeUpdate();
        }
    }

    private void insertSectionRelation(
            Connection con,
            int itemId,
            int sectionId
    ) throws SQLException {
        String sql = "INSERT INTO gift_shop.\"section-item\" "
                + "(section_id, item_id) VALUES (?, ?)";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sectionId);
            ps.setInt(2, itemId);
            ps.executeUpdate();
        }
    }

    private void insertSupplierRelation(Connection con, int itemId, String supplierCode)
            throws SQLException {
        Integer supplierId = findSupplierId(con, supplierCode);

        if (supplierId == null) {
            throw new SQLException("The selected supplier was not found.");
        }

        String sql = "INSERT INTO gift_shop.\"item-supplier\" (supplier_id, item_id) VALUES (?, ?)";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, supplierId);
            ps.setInt(2, itemId);
            ps.executeUpdate();
        }
    }

    private Integer findSectionId(Connection con, String sectionCode) throws SQLException {
        String sql = "SELECT section_id FROM gift_shop.\"section\" WHERE code = ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, sectionCode);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("section_id");
                }
            }
        }
        return null;
    }

    private Integer findManagerSectionId(Connection con) throws SQLException {
        if (!UserSession.isLoggedIn()) {
            return null;
        }

        String sql = "SELECT section_id "
                + "FROM gift_shop.\"manager-section\" "
                + "WHERE manager_id = ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, UserSession.getCurrentUser().getStaffId());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("section_id");
                }
            }
        }

        return null;
    }

    private void ensureManagerCanAccessItem(
            Connection con,
            int itemId
    ) throws SQLException {
        String sql = "SELECT 1 "
                + "FROM gift_shop.\"section-item\" si "
                + "JOIN gift_shop.\"manager-section\" ms "
                + "ON ms.section_id = si.section_id "
                + "WHERE si.item_id = ? AND ms.manager_id = ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, itemId);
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

    private Integer findSupplierId(Connection con, String supplierCode) throws SQLException {
        String sql = "SELECT supplier_id FROM gift_shop.supplier WHERE code = ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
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

        String sql = "SELECT code FROM gift_shop.\"section\" ORDER BY code ASC";

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                itemSection.getItems().add(rs.getString("code").trim());
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }

        selectChoiceValue(itemSection, selectedCode);
    }

    private void configureSectionManagerSection() {
        sectionBox.setVisible(false);
        sectionBox.setManaged(false);

        managerSectionId = null;
        managerSectionCode = null;
        itemSection.getItems().clear();

        if (!UserSession.isLoggedIn()) {
            itemSection.setValue(null);
            return;
        }

        String sql = "SELECT s.section_id, s.code "
                + "FROM gift_shop.\"manager-section\" ms "
                + "JOIN gift_shop.\"section\" s "
                + "ON s.section_id = ms.section_id "
                + "WHERE ms.manager_id = ?";

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, UserSession.getCurrentUser().getStaffId());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    managerSectionId = rs.getInt("section_id");
                    managerSectionCode = rs.getString("code").trim();
                    itemSection.getItems().add(managerSectionCode);
                    itemSection.setValue(managerSectionCode);
                    return;
                }
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }

        itemSection.setValue(null);
    }

    private void loadSuppliers(String selectedCode) {
        itemSupplier.getItems().clear();
        itemSupplier.getItems().add(NOT_ASSIGNED);

        String sql = "SELECT code FROM gift_shop.supplier ORDER BY code ASC";

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                itemSupplier.getItems().add(rs.getString("code").trim());
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }

        selectChoiceValue(itemSupplier, selectedCode);
    }

    private void selectChoiceValue(ChoiceBox<String> choiceBox, String selectedCode) {
        if (selectedCode != null && choiceBox.getItems().contains(selectedCode.trim())) {
            choiceBox.setValue(selectedCode.trim());
        } else {
            choiceBox.setValue(NOT_ASSIGNED);
        }
    }



    private String generateSku(Connection con) throws SQLException {
        String year = LocalDate.now().format(DateTimeFormatter.ofPattern("yy"));

        String sql = "SELECT COALESCE(MAX(CASE "
                + "WHEN TRIM(sku) ~ '^HGC[0-9]{6}$' "
                + "THEN CAST(SUBSTRING(TRIM(sku) FROM 6 FOR 4) AS INTEGER) "
                + "END), 0) "
                + "FROM gift_shop.item WHERE TRIM(sku) LIKE ?";

        int highestNumber = 0;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, "HGC" + year + "%");

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    highestNumber = rs.getInt(1);
                }
            }
        }

        int nextNumber = highestNumber + 1;

        if (nextNumber > 9999) {
            throw new SQLException("No more SKU numbers are available for this year.");
        }

        return "HGC" + year + String.format("%04d", nextNumber);
    }

   

    private String getTrimmedText(TextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    private int parseOptionalInteger(String value) {
        if (value == null || value.trim().isEmpty()) {
            return 0;
        }

        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private boolean hasSelection(String value) {
        return value != null && !NOT_ASSIGNED.equals(value);
    }

    private void finishSuccessfulSave() {
        if (onSaveCallback != null) {
            onSaveCallback.run();
        }
        closeStage();
    }

    private void rollbackTransaction(Connection con) {
        if (con == null) {
            return;
        }

        try {
            con.rollback();
            con.setAutoCommit(true);
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
    }

    private void closeStage() {
        Stage stage = (Stage) cancelBtn.getScene().getWindow();
        stage.close();
    }
}