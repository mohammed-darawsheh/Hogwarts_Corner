package com.example.hogwartscorner.controller;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.io.IOException;
import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.UserSession;
import com.example.hogwartscorner.model.Item;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class ItemController {

    @FXML
    private TableColumn<Item, BigDecimal> CostCol;

    @FXML
    private TableColumn<Item, String> ItemNameCol;

    @FXML
    private TableView<Item> ItemTable;

    @FXML
    private TableColumn<Item, BigDecimal> PriceCol;

    @FXML
    private TableColumn<Item, String> SKUCol;

    @FXML
    private TableColumn<Item, String> SectionCol;

    @FXML
    private TableColumn<Item, String> StateCol;

    @FXML
    private TableColumn<Item, Integer> StockCol;

    @FXML
    private TableColumn<Item, String> SupplierCol;

    @FXML
    private TableColumn<Item, Void> actionCol;

    @FXML
    private Button addItemBtn;

    @FXML
    private Button clearBtn;

    @FXML
    private Label dateLabel;

    @FXML
    private Label shopLabel;

    @FXML
    private ChoiceBox<String> filterBySection;

    @FXML
    private ChoiceBox<String> filterBySuppliers;

    @FXML
    private TextField searchBar;

    private final ObservableList<Item> allItems =
            FXCollections.observableArrayList();

    private final FilteredList<Item> filteredItems =
            new FilteredList<>(allItems);

    private boolean sectionManager;
    private Integer managerSectionId;

    @FXML
    public void initialize() {
        LocalDate today = LocalDate.now();

        dateLabel.setText(
                today.format(
                        DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")
                )
        );

        setupTableColumns();
        setupFilters();
        configurePageForCurrentUser();

        if (!sectionManager) {
            loadSections();
        }

        loadItems();

        searchBar.textProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );

        filterBySection.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );

        filterBySuppliers.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );
    }

    private void configurePageForCurrentUser() {
        sectionManager = UserSession.isLoggedIn()
                && "section_manager".equals(
                UserSession.getCurrentUser().getRole()
        );

        if (!sectionManager) {
            if (shopLabel != null) {
                shopLabel.setText("Shop Items");
            }
            return;
        }

        if (shopLabel != null) {
            shopLabel.setText("Section Items");
        }

        filterBySection.setVisible(false);
        filterBySection.setManaged(false);
        GridPane.setColumnIndex(filterBySuppliers, 1);

        managerSectionId = findManagerSectionId();
        addItemBtn.setDisable(managerSectionId == null);
    }

    private Integer findManagerSectionId() {
        if (!UserSession.isLoggedIn()) {
            return null;
        }

        String sql = "SELECT section_id "
                + "FROM gift_shop.\"manager-section\" "
                + "WHERE manager_id = ?";

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, UserSession.getCurrentUser().getStaffId());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("section_id");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }

    private void setupTableColumns() {
        SKUCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        formatSku(cellData.getValue().getSku())
                )
        );

        ItemNameCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getName()
                )
        );

        SectionCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        displayValue(cellData.getValue().getSectionCode())
                )
        );

        SupplierCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        displayValue(cellData.getValue().getSupplierCode())
                )
        );

        CostCol.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getCostPrice()
                )
        );

        PriceCol.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getSellingPrice()
                )
        );

        StockCol.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getStockQuantity()
                )
        );

        StateCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getItemState()
                )
        );

        setupStockColumn();
        setupStateColumn();
        setupActionsColumn();
    }

    private void setupStockColumn() {
        StockCol.setCellFactory(column ->
                new TableCell<Item, Integer>() {

                    @Override
                    protected void updateItem(
                            Integer quantity,
                            boolean empty
                    ) {
                        super.updateItem(quantity, empty);

                        if (empty
                                || quantity == null
                                || getIndex() < 0
                                || getIndex()
                                >= getTableView().getItems().size()) {

                            setGraphic(null);
                            setText(null);
                            return;
                        }

                        Item item = getTableView()
                                .getItems()
                                .get(getIndex());

                        Circle stockIndicator = new Circle(5);

                        if (quantity == 0) {
                            stockIndicator.setFill(
                                    Color.web("#D32F2F")
                            );
                        } else if (quantity
                                <= item.getLowStockThreshold()) {

                            stockIndicator.setFill(
                                    Color.web("#F57C00")
                            );
                        } else {
                            stockIndicator.setFill(
                                    Color.web("#388E3C")
                            );
                        }

                        Label quantityLabel = new Label(String.valueOf(quantity));

                        quantityLabel.setMinWidth(25);
                        quantityLabel.setPrefWidth(25);
                        quantityLabel.setMaxWidth(25);
                        quantityLabel.setAlignment(Pos.CENTER_LEFT);

                        HBox stockBox = new HBox(
                                7,
                                stockIndicator,
                                quantityLabel
                        );

                        stockBox.setAlignment(Pos.CENTER_LEFT);
                        stockBox.setMinWidth(42);
                        stockBox.setPrefWidth(42);
                        stockBox.setMaxWidth(42);

                        setText(null);
                        setGraphic(stockBox);
                        setAlignment(Pos.CENTER);
                    }
                }
        );
    }

    private void setupStateColumn() {
        StateCol.setCellFactory(column ->
                new TableCell<Item, String>() {

                    @Override
                    protected void updateItem(
                            String state,
                            boolean empty
                    ) {
                        super.updateItem(state, empty);

                        if (empty || state == null) {
                            setText(null);
                            setStyle("");
                            return;
                        }

                        setText(state);
                        setAlignment(Pos.CENTER);

                        if ("ACTIVE".equalsIgnoreCase(state)) {
                            setStyle(
                                    "-fx-text-fill: #2E7D32;" +
                                            "-fx-font-weight: bold;"
                            );
                        } else {
                            setStyle(
                                    "-fx-text-fill: #C62828;" +
                                            "-fx-font-weight: bold;"
                            );
                        }
                    }
                }
        );
    }

    private void setupActionsColumn() {
        actionCol.setText("Actions");

        actionCol.setCellFactory(column ->
                new TableCell<Item, Void>() {

                    private final Button editButton =
                            new Button("Edit");

                    private final Button stateButton =
                            new Button();

                    private final HBox buttonsBox =
                            new HBox(6, editButton, stateButton);

                    {
                        editButton.setStyle(
                                "-fx-background-color: #422717;" +
                                        "-fx-text-fill: #EEDC82;" +
                                        "-fx-font-size: 11px;" +
                                        "-fx-padding: 5 10;"
                        );

                        editButton.setOnAction(event -> {
                            if (getIndex() >= 0
                                    && getIndex()
                                    < getTableView().getItems().size()) {

                                Item item = getTableView()
                                        .getItems()
                                        .get(getIndex());

                                openEditItemForm(item);
                            }
                        });

                        stateButton.setOnAction(event -> {
                            if (getIndex() >= 0
                                    && getIndex()
                                    < getTableView().getItems().size()) {

                                Item item = getTableView()
                                        .getItems()
                                        .get(getIndex());

                                changeItemState(item);
                            }
                        });

                        buttonsBox.setAlignment(Pos.CENTER);
                    }

                    @Override
                    protected void updateItem(
                            Void value,
                            boolean empty
                    ) {
                        super.updateItem(value, empty);

                        if (empty
                                || getIndex() < 0
                                || getIndex()
                                >= getTableView().getItems().size()) {

                            setGraphic(null);
                            return;
                        }

                        Item item = getTableView()
                                .getItems()
                                .get(getIndex());

                        boolean hasSection =
                                item.getSectionCode() != null
                                        && !item.getSectionCode().trim().isEmpty();

                        if ("ACTIVE".equalsIgnoreCase(
                                item.getItemState())) {

                            stateButton.setText("Deactivate");
                            stateButton.setDisable(false);

                            stateButton.setStyle(
                                    "-fx-background-color: #C62828;" +
                                            "-fx-text-fill: white;" +
                                            "-fx-font-size: 11px;" +
                                            "-fx-padding: 5 10;"
                            );

                        } else {
                            stateButton.setText("Activate");

                            // Cannot activate an item without a section
                            stateButton.setDisable(!hasSection);

                            stateButton.setStyle(
                                    "-fx-background-color: #2E7D32;" +
                                            "-fx-text-fill: white;" +
                                            "-fx-font-size: 11px;" +
                                            "-fx-padding: 5 10;"
                            );
                        }

                        setGraphic(buttonsBox);
                        setAlignment(Pos.CENTER);
                    }
                }
        );
    }

    private void setupFilters() {
        filterBySection.getItems().clear();
        filterBySection.getItems().add("All Sections");
        filterBySection.setValue("All Sections");

        filterBySuppliers.getItems().setAll(
                "All",
                "Active",
                "Inactive",
                "Low Stock",
                "Out of Stock"
        );

        filterBySuppliers.setValue("All");
    }

    private void loadSections() {
        String sql = "SELECT code FROM gift_shop.\"section\" ORDER BY code ASC";

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                filterBySection.getItems().add(
                        rs.getString("code").trim()
                );
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadItems() {
        allItems.clear();

        String sql = "SELECT i.*, s.code AS section_code, sp.code AS supplier_code "
                + "FROM gift_shop.item i "
                + "LEFT JOIN gift_shop.\"section-item\" si ON i.item_id = si.item_id "
                + "LEFT JOIN gift_shop.\"section\" s ON si.section_id = s.section_id "
                + "LEFT JOIN gift_shop.\"item-supplier\" its ON i.item_id = its.item_id "
                + "LEFT JOIN gift_shop.supplier sp ON its.supplier_id = sp.supplier_id ";

        if (sectionManager) {
            sql += "JOIN gift_shop.\"manager-section\" ms "
                    + "ON ms.section_id = si.section_id "
                    + "WHERE ms.manager_id = ? ";
        }

        sql += "ORDER BY i.item_id ASC";

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            if (sectionManager) {
                ps.setInt(1, UserSession.getCurrentUser().getStaffId());
            }

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    Item item = new Item(
                            rs.getInt("item_id"),
                            rs.getString("sku").trim(),
                            rs.getString("name"),
                            trimValue(rs.getString("section_code")),
                            trimValue(rs.getString("supplier_code")),
                            rs.getBigDecimal("cost_price"),
                            rs.getBigDecimal("selling_price"),
                            rs.getInt("stock_quantity"),
                            rs.getInt("low_stock_threshold"),
                            rs.getString("item_state")
                    );

                    allItems.add(item);
                }
            }

            applyFilters();
            ItemTable.setItems(filteredItems);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void applyFilters() {
        String searchText;

        if (searchBar.getText() == null) {
            searchText = "";
        } else {
            searchText = searchBar
                    .getText()
                    .trim()
                    .toLowerCase();
        }

        String skuSearchText =
                searchText.replace("-", "");

        String selectedSection =
                filterBySection.getValue();

        String selectedStatus =
                filterBySuppliers.getValue();

        filteredItems.setPredicate(item -> {
            boolean matchesSearch =
                    item.getName()
                            .toLowerCase()
                            .contains(searchText)
                            ||
                            item.getSku()
                                    .toLowerCase()
                                    .contains(skuSearchText);

            boolean matchesSection =
                    selectedSection == null
                            || "All Sections".equals(selectedSection)
                            || selectedSection.equals(
                            item.getSectionCode()
                    );

            boolean matchesStatus = true;

            if ("Active".equals(selectedStatus)) {
                matchesStatus =
                        "ACTIVE".equalsIgnoreCase(
                                item.getItemState()
                        );
            } else if ("Inactive".equals(selectedStatus)) {
                matchesStatus =
                        "INACTIVE".equalsIgnoreCase(
                                item.getItemState()
                        );
            } else if ("Low Stock".equals(selectedStatus)) {
                matchesStatus =
                        item.getStockQuantity() > 0
                                &&
                                item.getStockQuantity()
                                        <= item.getLowStockThreshold();
            } else if ("Out of Stock".equals(selectedStatus)) {
                matchesStatus =
                        item.getStockQuantity() == 0;
            }

            return matchesSearch
                    && matchesSection
                    && matchesStatus;
        });
    }

    private void changeItemState(Item item) {
        String sql;
        String newState;

        if (item.getItemState().equalsIgnoreCase("ACTIVE")) {
            newState = "INACTIVE";
        } else {
            newState = "ACTIVE";
        }

        sql = "UPDATE gift_shop.item AS target "
                + "SET item_state = CAST(? AS gift_shop.active_state) "
                + "WHERE target.item_id = ? ";

        if (sectionManager) {
            sql += "AND EXISTS ("
                    + "SELECT 1 "
                    + "FROM gift_shop.\"section-item\" si "
                    + "JOIN gift_shop.\"manager-section\" ms "
                    + "ON ms.section_id = si.section_id "
                    + "WHERE si.item_id = target.item_id "
                    + "AND ms.manager_id = ?"
                    + ")";
        }

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, newState);
            ps.setInt(2, item.getItemId());

            if (sectionManager) {
                ps.setInt(3, UserSession.getCurrentUser().getStaffId());
            }

            if (ps.executeUpdate() != 1) {
                loadItems();
                return;
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return;
        }

        loadItems();
    }

    private void openEditItemForm(Item item) {
        if (sectionManager && !managerCanAccessItem(item.getItemId())) {
            loadItems();
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/EditItem.fxml"
                    )
            );

            Parent root = loader.load();

            EditItemController editController =
                    loader.getController();

            editController.setItem(item);
            editController.setOnSaveCallback(
                    this::loadItems
            );

            Stage stage = new Stage();

            stage.initModality(
                    Modality.APPLICATION_MODAL
            );

            stage.initOwner(
                    ItemTable.getScene().getWindow()
            );

            stage.setTitle("Edit Item");
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.sizeToScene();
            stage.showAndWait();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private boolean managerCanAccessItem(int itemId) {
        if (!sectionManager || !UserSession.isLoggedIn()) {
            return !sectionManager;
        }

        String sql = "SELECT 1 "
                + "FROM gift_shop.\"section-item\" si "
                + "JOIN gift_shop.\"manager-section\" ms "
                + "ON ms.section_id = si.section_id "
                + "WHERE si.item_id = ? AND ms.manager_id = ?";

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, itemId);
            ps.setInt(2, UserSession.getCurrentUser().getStaffId());

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private String trimValue(String value) {
        if (value == null) {
            return null;
        }

        return value.trim();
    }
    private String formatSku(String sku) {
        if (sku == null) {
            return "";
        }

        String cleanSku =
                sku.trim().replace("-", "");

        if (cleanSku.length() == 9) {
            return cleanSku.substring(0, 3)
                    + "-"
                    + cleanSku.substring(3, 5)
                    + "-"
                    + cleanSku.substring(5);
        }

        return cleanSku;
    }

    private String displayValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "-";
        }

        return value.trim();
    }

    @FXML
    void clearFilters(ActionEvent event) {
        searchBar.clear();

        if (!sectionManager) {
            filterBySection.setValue("All Sections");
        }

        filterBySuppliers.setValue("All");

        applyFilters();
    }

    @FXML
    void openAddItemForm(ActionEvent event) {
        if (sectionManager && managerSectionId == null) {
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/ItemForm.fxml"
                    )
            );

            Parent root = loader.load();

            ItemFormController formController =
                    loader.getController();

            formController.setAddMode();

            formController.setOnSaveCallback(
                    this::loadItems
            );

            Stage stage = new Stage();

            stage.initModality(
                    Modality.APPLICATION_MODAL
            );

            stage.setTitle("New Item");
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.sizeToScene();
            stage.showAndWait();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
