package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.UserSession;
import com.example.hogwartscorner.model.Customer;
import com.example.hogwartscorner.model.Item;
import com.example.hogwartscorner.report.SaleReportViewer;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ProcessSaleController {

    private static final String ALL_SECTIONS = "All Sections";
    private static final BigDecimal POINT_VALUE = new BigDecimal("0.05");
    private static final BigDecimal MAX_DISCOUNT_RATE = new BigDecimal("0.10");

    @FXML
    private TableColumn<Item, String> SKU;

    @FXML
    private TableColumn<Item, Void> action;

    @FXML
    private ToggleButton card;

    @FXML
    private ToggleButton cash;

    @FXML
    private Button choseCustomer;

    @FXML
    private Button clearCustomer;

    @FXML
    private VBox contentArea;

    @FXML
    private VBox customerDetailsBox;

    @FXML
    private TableColumn<Customer, String> customerName;

    @FXML
    private Label customerNameDisplay;

    @FXML
    private TableView<Customer> customerTable;

    @FXML
    private Label dateLabel;

    @FXML
    private Label discount;

    @FXML
    private ChoiceBox<String> filterBySection;

    @FXML
    private TableColumn<Item, String> itemName;

    @FXML
    private TableView<Item> itemsTable;

    @FXML
    private TableColumn<Customer, String> phone;

    @FXML
    private TableColumn<Customer, Integer> points;

    @FXML
    private Label pointsRuleLabel;

    @FXML
    private TableColumn<Item, BigDecimal> price;

    @FXML
    private Button process;

    @FXML
    private Label processMessage;

    @FXML
    private Button registerCustomer;

    @FXML
    private TextField searchBar;

    @FXML
    private TableColumn<Item, Integer> stock;

    @FXML
    private Label subTotal;

    @FXML
    private Label total;

    @FXML
    private TextField usePoints;

    @FXML
    private Label warning;

    private final ObservableList<Item> availableItems =
            FXCollections.observableArrayList();

    private final FilteredList<Item> filteredItems =
            new FilteredList<>(availableItems, item -> true);

    private final ObservableList<Customer> selectedCustomerRow =
            FXCollections.observableArrayList();

    private final Map<Integer, CartEntry> cart = new LinkedHashMap<>();
    private final ToggleGroup paymentGroup = new ToggleGroup();

    private Customer selectedCustomer;

    @FXML
    public void initialize() {
        dateLabel.setText(
                LocalDate.now().format(
                        DateTimeFormatter.ofPattern(
                                "EEEE, dd MMMM yyyy"
                        )
                )
        );

        setupItemsTable();
        setupCustomerTable();
        setupPaymentButtons();
        setupPointsField();
        setupFilters();

        loadSections();
        loadItems();
        clearSelectedCustomer(null);
        updateSaleSummary();
    }

    private void setupItemsTable() {
        SKU.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getSku()
                )
        );

        itemName.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getName()
                )
        );

        price.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getSellingPrice()
                )
        );

        price.setCellFactory(column ->
                new TableCell<Item, BigDecimal>() {
                    @Override
                    protected void updateItem(
                            BigDecimal value,
                            boolean empty
                    ) {
                        super.updateItem(value, empty);
                        setText(empty || value == null
                                ? null
                                : formatMoney(value));
                        setAlignment(Pos.CENTER);
                    }
                }
        );

        stock.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getStockQuantity()
                )
        );

        setupAddButtonColumn();
        itemsTable.setItems(filteredItems);
        itemsTable.setPlaceholder(
                createTablePlaceholder("No available items found")
        );
    }

    private void setupAddButtonColumn() {
        action.setSortable(false);

        action.setCellFactory(column ->
                new TableCell<Item, Void>() {
                    private final Button addButton = new Button("Add");

                    {
                        addButton.setPrefWidth(62.0);
                        addButton.setOnAction(event -> {
                            Item item = getRowItem();

                            if (item != null) {
                                addItemToCart(item);
                            }
                        });
                    }

                    private Item getRowItem() {
                        int index = getIndex();

                        if (index < 0
                                || index >= getTableView().getItems().size()) {
                            return null;
                        }

                        return getTableView().getItems().get(index);
                    }

                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);

                        if (empty || getRowItem() == null) {
                            setGraphic(null);
                            return;
                        }

                        setGraphic(addButton);
                        setAlignment(Pos.CENTER);
                    }
                }
        );
    }

    private void setupCustomerTable() {
        customerName.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getName()
                )
        );

        phone.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getFormattedPhoneNumber()
                )
        );

        points.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getLoyaltyPoints()
                )
        );

        customerTable.setItems(selectedCustomerRow);
        customerTable.setSelectionModel(null);
        customerTable.setPlaceholder(
                createTablePlaceholder(
                        "Guest sale - no customer selected"
                )
        );
    }

    private void setupPaymentButtons() {
        cash.setToggleGroup(paymentGroup);
        card.setToggleGroup(paymentGroup);
        paymentGroup.selectToggle(null);

        paymentGroup.selectedToggleProperty().addListener(
                (observable, oldValue, newValue) -> {
                    clearProcessMessage();
                    updateProcessButton();
                }
        );
    }

    private void setupPointsField() {
        usePoints.setTextFormatter(
                new TextFormatter<String>(change -> {
                    String newValue = change.getControlNewText();

                    return newValue.matches("\\d{0,9}")
                            ? change
                            : null;
                })
        );

        usePoints.textProperty().addListener(
                (observable, oldValue, newValue) -> {
                    clearProcessMessage();
                    updateSaleSummary();
                }
        );
    }

    private void setupFilters() {
        searchBar.textProperty().addListener(
                (observable, oldValue, newValue) -> applyItemFilters()
        );

        filterBySection.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyItemFilters()
        );
    }

    private void loadSections() {
        filterBySection.getItems().clear();
        filterBySection.getItems().add(ALL_SECTIONS);

        String sql =
                "SELECT code FROM gift_shop.\"section\" " +
                        "ORDER BY code";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    filterBySection.getItems().add(
                            result.getString("code").trim()
                    );
                }
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
            setProcessMessage("Could not load sections", true);
        }

        filterBySection.setValue(ALL_SECTIONS);
    }

    private void loadItems() {
        availableItems.clear();

        String sql =
                "SELECT i.item_id, i.sku, i.name, " +
                        "s.code AS section_code, " +
                        "sup.code AS supplier_code, " +
                        "i.cost_price, i.selling_price, " +
                        "i.stock_quantity, i.low_stock_threshold, " +
                        "i.item_state " +
                        "FROM gift_shop.item i " +
                        "JOIN gift_shop.\"section-item\" si " +
                        "ON si.item_id = i.item_id " +
                        "JOIN gift_shop.\"section\" s " +
                        "ON s.section_id = si.section_id " +
                        "LEFT JOIN gift_shop.\"item-supplier\" isp " +
                        "ON isp.item_id = i.item_id " +
                        "LEFT JOIN gift_shop.supplier sup " +
                        "ON sup.supplier_id = isp.supplier_id " +
                        "WHERE i.item_state = 'ACTIVE' " +
                        "AND i.stock_quantity > 0 " +
                        "ORDER BY i.name";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    availableItems.add(new Item(
                            result.getInt("item_id"),
                            result.getString("sku").trim(),
                            result.getString("name"),
                            result.getString("section_code").trim(),
                            trimNullable(result.getString("supplier_code")),
                            result.getBigDecimal("cost_price"),
                            result.getBigDecimal("selling_price"),
                            result.getInt("stock_quantity"),
                            result.getInt("low_stock_threshold"),
                            result.getString("item_state")
                    ));
                }
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
            itemsTable.setPlaceholder(
                    createTablePlaceholder(
                            "Could not load available items"
                    )
            );
            setProcessMessage("Could not load available items", true);
        }

        applyItemFilters();
    }

    private String trimNullable(String value) {
        return value == null ? null : value.trim();
    }

    private void applyItemFilters() {
        String search = searchBar.getText() == null
                ? ""
                : searchBar.getText().trim().toLowerCase(Locale.ROOT);

        String selectedSection = filterBySection.getValue();

        filteredItems.setPredicate(item -> {
            boolean matchesSearch = search.isEmpty()
                    || item.getName().toLowerCase(Locale.ROOT).contains(search)
                    || item.getSku().toLowerCase(Locale.ROOT).contains(search);

            boolean matchesSection = selectedSection == null
                    || ALL_SECTIONS.equals(selectedSection)
                    || selectedSection.equals(item.getSectionCode());

            return matchesSearch && matchesSection;
        });
    }

    private void addItemToCart(Item item) {
        clearProcessMessage();
        CartEntry existingEntry = cart.get(item.getItemId());

        if (existingEntry != null) {
            changeQuantity(item.getItemId(), 1);
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/SaleItem.fxml"
                    )
            );

            Parent itemView = loader.load();
            SaleItemController controller = loader.getController();

            CartEntry entry = new CartEntry(
                    item,
                    1,
                    itemView,
                    controller
            );

            controller.configure(
                    item,
                    entry.quantity,
                    () -> changeQuantity(item.getItemId(), 1),
                    () -> changeQuantity(item.getItemId(), -1),
                    () -> removeItemFromCart(item.getItemId())
            );

            cart.put(item.getItemId(), entry);
            contentArea.getChildren().add(itemView);
            updateSaleSummary();

        } catch (IOException exception) {
            exception.printStackTrace();
            setProcessMessage("Could not add the selected item", true);
        }
    }

    private void changeQuantity(int itemId, int change) {
        CartEntry entry = cart.get(itemId);

        if (entry == null) {
            return;
        }

        int newQuantity = entry.quantity + change;

        if (newQuantity < 1
                || newQuantity > entry.item.getStockQuantity()) {
            return;
        }

        clearProcessMessage();
        entry.quantity = newQuantity;
        entry.controller.updateQuantity(
                entry.quantity,
                entry.item.getStockQuantity()
        );
        updateSaleSummary();
    }

    private void removeItemFromCart(int itemId) {
        CartEntry entry = cart.remove(itemId);

        if (entry == null) {
            return;
        }

        clearProcessMessage();
        contentArea.getChildren().remove(entry.view);
        updateSaleSummary();
    }

    @FXML
    private void openChoseCustomer(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/ChooseCustomer.fxml"
                    )
            );

            Parent root = loader.load();
            ChooseCustomerController controller = loader.getController();
            controller.setOnCustomerChosen(this::selectCustomer);

            showModalWindow(
                    root,
                    "Choose Customer",
                    choseCustomer
            );

        } catch (IOException exception) {
            exception.printStackTrace();
            setProcessMessage("Could not open customer selection", true);
        }
    }

    @FXML
    private void openRegisterCustomer(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/EditCustomerForm.fxml"
                    )
            );

            Parent root = loader.load();
            EditCustomerFormController controller = loader.getController();
            controller.setCreateMode();
            controller.setOnCustomerSaved(this::selectCustomer);

            showModalWindow(
                    root,
                    "Register Customer",
                    registerCustomer
            );

        } catch (IOException exception) {
            exception.printStackTrace();
            setProcessMessage("Could not open customer registration", true);
        }
    }

    private void showModalWindow(
            Parent root,
            String title,
            Node ownerNode
    ) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);

        if (ownerNode.getScene() != null) {
            stage.initOwner(ownerNode.getScene().getWindow());
        }

        stage.setTitle(title);
        stage.setScene(new Scene(root));
        stage.setResizable(false);
        stage.sizeToScene();
        stage.showAndWait();
    }

    private void selectCustomer(Customer customer) {
        selectedCustomer = customer;
        selectedCustomerRow.setAll(customer);
        customerNameDisplay.setText(customer.getName());
        clearCustomer.setDisable(false);
        usePoints.setDisable(false);
        usePoints.clear();
        setCustomerDetailsVisible(true);
        clearProcessMessage();
        updateSaleSummary();
    }

    @FXML
    private void clearSelectedCustomer(ActionEvent event) {
        selectedCustomer = null;
        selectedCustomerRow.clear();
        customerNameDisplay.setText("Guest");
        clearCustomer.setDisable(true);
        usePoints.clear();
        usePoints.setDisable(true);
        setCustomerDetailsVisible(false);
        warning.setText("");
        clearProcessMessage();
        updateSaleSummary();
    }

    private void setCustomerDetailsVisible(boolean visible) {
        customerDetailsBox.setVisible(visible);
        customerDetailsBox.setManaged(visible);
    }

    private void updateSaleSummary() {
        BigDecimal subtotalValue = calculateCartSubtotal();
        PointsValidation pointsValidation = validatePoints(subtotalValue, true);

        BigDecimal discountValue = pointsValidation.valid
                ? pointsValidation.discount
                : BigDecimal.ZERO;

        BigDecimal totalValue = subtotalValue
                .subtract(discountValue)
                .max(BigDecimal.ZERO);

        subTotal.setText(formatMoney(subtotalValue));
        discount.setText(formatMoney(discountValue));
        total.setText(formatMoney(totalValue));

        updateProcessButton(pointsValidation.valid);
    }

    private BigDecimal calculateCartSubtotal() {
        BigDecimal subtotalValue = BigDecimal.ZERO;

        for (CartEntry entry : cart.values()) {
            subtotalValue = subtotalValue.add(
                    entry.item.getSellingPrice().multiply(
                            BigDecimal.valueOf(entry.quantity)
                    )
            );
        }

        return subtotalValue.setScale(2, RoundingMode.HALF_UP);
    }

    private PointsValidation validatePoints(
            BigDecimal subtotalValue,
            boolean updateMessage
    ) {
        String text = usePoints.getText() == null
                ? ""
                : usePoints.getText().trim();

        int requestedPoints = text.isEmpty()
                ? 0
                : Integer.parseInt(text);

        if (selectedCustomer == null) {
            if (updateMessage) {
                pointsRuleLabel.setText(
                        "Choose a customer to redeem points"
                );
                warning.setText(requestedPoints == 0
                        ? ""
                        : "Points cannot be used for a guest sale");
            }

            return new PointsValidation(
                    requestedPoints == 0,
                    requestedPoints,
                    BigDecimal.ZERO
            );
        }

        int availablePoints = selectedCustomer.getLoyaltyPoints();
        int maximumByInvoice = maximumPointsForSubtotal(subtotalValue);
        int maximumAllowed = Math.min(availablePoints, maximumByInvoice);

        if (updateMessage) {
            pointsRuleLabel.setText(
                    "Available: " + availablePoints
                            + " | Maximum now: " + maximumAllowed
                            + " | 100 points = 5.00 ₪"
            );
        }

        if (requestedPoints > availablePoints) {
            if (updateMessage) {
                warning.setText(
                        "Customer only has " + availablePoints + " points"
                );
            }

            return new PointsValidation(
                    false,
                    requestedPoints,
                    BigDecimal.ZERO
            );
        }

        if (requestedPoints > maximumByInvoice) {
            if (updateMessage) {
                warning.setText(
                        "Maximum allowed for this sale is "
                                + maximumAllowed + " points"
                );
            }

            return new PointsValidation(
                    false,
                    requestedPoints,
                    BigDecimal.ZERO
            );
        }

        if (updateMessage) {
            warning.setText("");
        }

        BigDecimal discountValue = POINT_VALUE
                .multiply(BigDecimal.valueOf(requestedPoints))
                .setScale(2, RoundingMode.HALF_UP);

        return new PointsValidation(
                true,
                requestedPoints,
                discountValue
        );
    }

    private int maximumPointsForSubtotal(BigDecimal subtotalValue) {
        BigDecimal maximumDiscount = subtotalValue
                .multiply(MAX_DISCOUNT_RATE);

        BigDecimal pointsValue = maximumDiscount.divide(
                POINT_VALUE,
                0,
                RoundingMode.DOWN
        );

        if (pointsValue.compareTo(
                BigDecimal.valueOf(Integer.MAX_VALUE)
        ) > 0) {
            return Integer.MAX_VALUE;
        }

        return pointsValue.intValue();
    }

    private void updateProcessButton() {
        updateProcessButton(
                validatePoints(calculateCartSubtotal(), false).valid
        );
    }

    private void updateProcessButton(boolean pointsAreValid) {
        process.setDisable(
                cart.isEmpty()
                        || paymentGroup.getSelectedToggle() == null
                        || !pointsAreValid
        );
    }

    @FXML
    private void processSale(ActionEvent event) {
        BigDecimal displayedSubtotal = calculateCartSubtotal();
        PointsValidation initialValidation =
                validatePoints(displayedSubtotal, true);

        if (cart.isEmpty()) {
            setProcessMessage("Add at least one item", true);
            return;
        }

        if (paymentGroup.getSelectedToggle() == null) {
            setProcessMessage("Choose Cash or Card", true);
            return;
        }

        if (!initialValidation.valid) {
            setProcessMessage("Check the redeemed points", true);
            return;
        }

        UserSession currentUser = UserSession.getCurrentUser();

        if (currentUser == null
                || !"cashier".equalsIgnoreCase(currentUser.getRole())) {
            setProcessMessage(
                    "Only a logged-in cashier can process a sale",
                    true
            );
            return;
        }

        process.setDisable(true);

        Connection connection = null;
        boolean oldAutoCommit = true;
        int completedSaleId = -1;
        int completedEarnedPoints = 0;

        try {
            connection = DBConnection.getInstance().getConnection();
            oldAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            validateCashier(connection, currentUser.getStaffId());

            Map<Integer, LockedItem> lockedItems =
                    lockAndValidateItems(connection);

            BigDecimal databaseSubtotal = calculateLockedSubtotal(
                    lockedItems
            );

            int customerBalance = selectedCustomer == null
                    ? 0
                    : lockAndGetCustomerBalance(
                    connection,
                    selectedCustomer.getCustomerId()
            );

            int redeemedPoints = initialValidation.points;
            validateRedeemedPoints(
                    databaseSubtotal,
                    customerBalance,
                    redeemedPoints
            );

            BigDecimal discountValue = POINT_VALUE
                    .multiply(BigDecimal.valueOf(redeemedPoints))
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal finalTotal = databaseSubtotal
                    .subtract(discountValue)
                    .setScale(2, RoundingMode.HALF_UP);

            int earnedPoints = selectedCustomer == null
                    ? 0
                    : calculateEarnedPoints(finalTotal);

            int updatedPointBalance = selectedCustomer == null
                    ? 0
                    : calculateUpdatedPointBalance(
                    customerBalance,
                    redeemedPoints,
                    earnedPoints
            );
            String paymentMethod = cash.isSelected()
                    ? "cash"
                    : "card";

            int saleId = insertSale(
                    connection,
                    redeemedPoints,
                    paymentMethod,
                    currentUser.getStaffId()
            );

            if (selectedCustomer != null) {
                insertCustomerSale(
                        connection,
                        selectedCustomer.getCustomerId(),
                        saleId
                );
            }

            insertSaleItemsAndUpdateStock(
                    connection,
                    saleId,
                    currentUser.getStaffId(),
                    lockedItems
            );

            if (selectedCustomer != null) {
                updateCustomerPoints(
                        connection,
                        selectedCustomer.getCustomerId(),
                        updatedPointBalance
                );
            }

            connection.commit();

            completedSaleId = saleId;
            completedEarnedPoints = earnedPoints;

        } catch (SaleValidationException exception) {
            rollbackQuietly(connection);
            setProcessMessage(exception.getMessage(), true);

        } catch (SQLException exception) {
            rollbackQuietly(connection);
            exception.printStackTrace();
            setProcessMessage(
                    "The sale was not saved. Please try again",
                    true
            );

        } finally {
            restoreAutoCommit(connection, oldAutoCommit);
            updateProcessButton();
        }

        if (completedSaleId != -1) {
            finishSuccessfulSale(
                    completedSaleId,
                    completedEarnedPoints
            );

            if (showPrintInvoiceConfirmation(completedSaleId)) {
                SaleReportViewer.show(completedSaleId, 0);
            }
        }
    }

    private boolean showPrintInvoiceConfirmation(int saleId) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/Warning.fxml"
                    )
            );

            Parent root = loader.load();
            WarningController controller = loader.getController();

            controller.configure(
                    "Print Invoice",
                    "Sale #" + saleId + " completed successfully.\n"
                            + "Do you want to print the invoice?",
                    "Print",
                    "No"
            );

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);

            if (process.getScene() != null) {
                stage.initOwner(process.getScene().getWindow());
            }

            stage.setTitle("Print Invoice");
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.sizeToScene();
            stage.showAndWait();

            return controller.isConfirmed();

        } catch (IOException exception) {
            exception.printStackTrace();
            setProcessMessage(
                    "Sale completed, but the print confirmation could not open",
                    true
            );
            return false;
        }
    }

    private void validateCashier(
            Connection connection,
            int staffId
    ) throws SQLException, SaleValidationException {
        String sql =
                "SELECT 1 " +
                        "FROM gift_shop.cashier c " +
                        "JOIN gift_shop.staff_member sm " +
                        "ON sm.staff_id = c.staff_id " +
                        "WHERE c.cashier_id = ? " +
                        "AND sm.staff_state = 'ACTIVE' " +
                        "AND sm.staff_role = 'cashier' " +
                        "FOR UPDATE OF sm";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {
            statement.setInt(1, staffId);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SaleValidationException(
                            "The cashier account is not active"
                    );
                }
            }
        }
    }

    private Map<Integer, LockedItem> lockAndValidateItems(
            Connection connection
    ) throws SQLException, SaleValidationException {
        List<CartEntry> entries = new ArrayList<>(cart.values());
        entries.sort(Comparator.comparingInt(
                entry -> entry.item.getItemId()
        ));

        Map<Integer, LockedItem> lockedItems = new LinkedHashMap<>();

        String sql =
                "SELECT name, selling_price, stock_quantity, item_state " +
                        "FROM gift_shop.item " +
                        "WHERE item_id = ? " +
                        "FOR UPDATE";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            for (CartEntry entry : entries) {
                statement.setInt(1, entry.item.getItemId());

                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        throw new SaleValidationException(
                                entry.item.getName() + " no longer exists"
                        );
                    }

                    String state = result.getString("item_state");
                    int currentStock = result.getInt("stock_quantity");
                    BigDecimal currentPrice =
                            result.getBigDecimal("selling_price");

                    if (!"ACTIVE".equalsIgnoreCase(state)) {
                        throw new SaleValidationException(
                                entry.item.getName() + " is no longer active"
                        );
                    }

                    if (currentStock < entry.quantity) {
                        throw new SaleValidationException(
                                "Only " + currentStock + " of "
                                        + entry.item.getName()
                                        + " are currently available"
                        );
                    }

                    if (currentPrice.compareTo(
                            entry.item.getSellingPrice()
                    ) != 0) {
                        throw new SaleValidationException(
                                "The price of " + entry.item.getName()
                                        + " changed. Remove it and add it again"
                        );
                    }

                    lockedItems.put(
                            entry.item.getItemId(),
                            new LockedItem(
                                    entry.item.getItemId(),
                                    result.getString("name"),
                                    currentPrice,
                                    entry.quantity
                            )
                    );
                }
            }
        }

        return lockedItems;
    }

    private BigDecimal calculateLockedSubtotal(
            Map<Integer, LockedItem> lockedItems
    ) {
        BigDecimal value = BigDecimal.ZERO;

        for (LockedItem item : lockedItems.values()) {
            value = value.add(
                    item.price.multiply(
                            BigDecimal.valueOf(item.quantity)
                    )
            );
        }

        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private int lockAndGetCustomerBalance(
            Connection connection,
            int customerId
    ) throws SQLException, SaleValidationException {
        String sql =
                "SELECT loyalty_points_balance " +
                        "FROM gift_shop.customer " +
                        "WHERE customer_id = ? " +
                        "FOR UPDATE";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SaleValidationException(
                            "The selected customer no longer exists"
                    );
                }

                return result.getInt("loyalty_points_balance");
            }
        }
    }

    private void validateRedeemedPoints(
            BigDecimal subtotalValue,
            int customerBalance,
            int redeemedPoints
    ) throws SaleValidationException {
        if (selectedCustomer == null && redeemedPoints > 0) {
            throw new SaleValidationException(
                    "Points cannot be used for a guest sale"
            );
        }

        if (redeemedPoints > customerBalance) {
            throw new SaleValidationException(
                    "The customer points balance changed. Available: "
                            + customerBalance
            );
        }

        int maximumAllowed = maximumPointsForSubtotal(subtotalValue);

        if (redeemedPoints > maximumAllowed) {
            throw new SaleValidationException(
                    "The discount cannot exceed 10% of the subtotal"
            );
        }
    }

    private int calculateEarnedPoints(
            BigDecimal finalTotal
    ) throws SaleValidationException {
        BigDecimal earned = finalTotal.setScale(0, RoundingMode.DOWN);

        if (earned.compareTo(
                BigDecimal.valueOf(Integer.MAX_VALUE)
        ) > 0) {
            throw new SaleValidationException(
                    "The invoice total is too large"
            );
        }

        return earned.intValue();
    }

    private int calculateUpdatedPointBalance(
            int currentBalance,
            int redeemedPoints,
            int earnedPoints
    ) throws SaleValidationException {
        long updatedBalance = (long) currentBalance
                - redeemedPoints
                + earnedPoints;

        if (updatedBalance < 0
                || updatedBalance > Integer.MAX_VALUE) {
            throw new SaleValidationException(
                    "The customer points balance is too large"
            );
        }

        return (int) updatedBalance;
    }

    private int insertSale(
            Connection connection,
            int redeemedPoints,
            String paymentMethod,
            int cashierId
    ) throws SQLException {
        String sql =
                "INSERT INTO gift_shop.sale " +
                        "(redeemed_points, payment_method, cashier_id) " +
                        "VALUES (?, CAST(? AS gift_shop.payment), ?) " +
                        "RETURNING sale_id";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {
            statement.setInt(1, redeemedPoints);
            statement.setString(2, paymentMethod);
            statement.setInt(3, cashierId);

            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt("sale_id");
            }
        }
    }

    private void insertCustomerSale(
            Connection connection,
            int customerId,
            int saleId
    ) throws SQLException {
        String sql =
                "INSERT INTO gift_shop.\"customer-sale\" " +
                        "(customer_id, sale_id) VALUES (?, ?)";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            statement.setInt(2, saleId);
            statement.executeUpdate();
        }
    }

    private void insertSaleItemsAndUpdateStock(
            Connection connection,
            int saleId,
            int cashierId,
            Map<Integer, LockedItem> lockedItems
    ) throws SQLException {
        String saleItemSql =
                "INSERT INTO gift_shop.sale_item " +
                        "(sale_id, line_number, item_name, unit_price, " +
                        "quantity, item_id) VALUES (?, ?, ?, ?, ?, ?)";

        String stockSql =
                "UPDATE gift_shop.item " +
                        "SET stock_quantity = stock_quantity - ? " +
                        "WHERE item_id = ?";

        String transactionSql =
                "INSERT INTO gift_shop.inventory_transaction " +
                        "(note, quantity_changed, staff_id, \"type\", item_id) " +
                        "VALUES (?, ?, ?, " +
                        "CAST(? AS gift_shop.transaction_type), ?)";

        try (PreparedStatement saleItemStatement =
                     connection.prepareStatement(saleItemSql);
             PreparedStatement stockStatement =
                     connection.prepareStatement(stockSql);
             PreparedStatement transactionStatement =
                     connection.prepareStatement(transactionSql)) {

            int lineNumber = 1;

            for (CartEntry cartEntry : cart.values()) {
                LockedItem item = lockedItems.get(
                        cartEntry.item.getItemId()
                );

                saleItemStatement.setInt(1, saleId);
                saleItemStatement.setInt(2, lineNumber++);
                saleItemStatement.setString(3, item.name);
                saleItemStatement.setBigDecimal(4, item.price);
                saleItemStatement.setInt(5, item.quantity);
                saleItemStatement.setInt(6, item.itemId);
                saleItemStatement.executeUpdate();

                stockStatement.setInt(1, item.quantity);
                stockStatement.setInt(2, item.itemId);
                stockStatement.executeUpdate();

                transactionStatement.setString(
                        1,
                        "Sold in sale #" + saleId
                );
                transactionStatement.setInt(2, item.quantity);
                transactionStatement.setInt(3, cashierId);
                transactionStatement.setString(4, "Stock out");
                transactionStatement.setInt(5, item.itemId);
                transactionStatement.executeUpdate();
            }
        }
    }

    private void updateCustomerPoints(
            Connection connection,
            int customerId,
            int newBalance
    ) throws SQLException {
        String sql =
                "UPDATE gift_shop.customer " +
                        "SET loyalty_points_balance = ? " +
                        "WHERE customer_id = ?";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {
            statement.setInt(1, newBalance);
            statement.setInt(2, customerId);
            statement.executeUpdate();
        }
    }

    private void finishSuccessfulSale(
            int saleId,
            int earnedPoints
    ) {
        boolean hadCustomer = selectedCustomer != null;

        cart.clear();
        contentArea.getChildren().clear();
        paymentGroup.selectToggle(null);
        clearSelectedCustomer(null);
        searchBar.clear();
        filterBySection.setValue(ALL_SECTIONS);
        loadItems();
        updateSaleSummary();

        String message = "Sale #" + saleId + " completed successfully";

        if (hadCustomer) {
            message += ". Customer earned " + earnedPoints + " points";
        }

        setProcessMessage(message, false);
    }

    private void rollbackQuietly(Connection connection) {
        if (connection == null) {
            return;
        }

        try {
            connection.rollback();
        } catch (SQLException ignored) {
        }
    }

    private void restoreAutoCommit(
            Connection connection,
            boolean oldAutoCommit
    ) {
        if (connection == null) {
            return;
        }

        try {
            connection.setAutoCommit(oldAutoCommit);
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
    }

    private String formatMoney(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP)
                .toPlainString() + " ₪";
    }

    private Label createTablePlaceholder(String text) {
        Label label = new Label(text);
        label.setTextFill(Color.web("#422717"));
        return label;
    }

    private void setProcessMessage(String message, boolean error) {
        processMessage.setText(message);
        processMessage.setTextFill(
                error ? Color.web("#B00020") : Color.web("#2E7D32")
        );
    }

    private void clearProcessMessage() {
        processMessage.setText("");
    }

    private static class CartEntry {
        private final Item item;
        private int quantity;
        private final Node view;
        private final SaleItemController controller;

        private CartEntry(
                Item item,
                int quantity,
                Node view,
                SaleItemController controller
        ) {
            this.item = item;
            this.quantity = quantity;
            this.view = view;
            this.controller = controller;
        }
    }

    private static class LockedItem {
        private final int itemId;
        private final String name;
        private final BigDecimal price;
        private final int quantity;

        private LockedItem(
                int itemId,
                String name,
                BigDecimal price,
                int quantity
        ) {
            this.itemId = itemId;
            this.name = name;
            this.price = price;
            this.quantity = quantity;
        }
    }

    private static class PointsValidation {
        private final boolean valid;
        private final int points;
        private final BigDecimal discount;

        private PointsValidation(
                boolean valid,
                int points,
                BigDecimal discount
        ) {
            this.valid = valid;
            this.points = points;
            this.discount = discount;
        }
    }

    private static class SaleValidationException extends Exception {
        private SaleValidationException(String message) {
            super(message);
        }
    }
}