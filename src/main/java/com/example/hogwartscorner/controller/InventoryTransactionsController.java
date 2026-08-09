package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.model.InventoryTransaction;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

public class InventoryTransactionsController {

    private static final String ALL_TYPES = "All Types";
    private static final String ALL_SECTIONS = "All Sections";

    @FXML
    private TableColumn<InventoryTransaction, String> DateCol;

    @FXML
    private TableView<InventoryTransaction> InventoryTransactionTable;

    @FXML
    private TableColumn<InventoryTransaction, String> ItemNameCol;

    @FXML
    private TableColumn<InventoryTransaction, String> NoteCol;

    @FXML
    private TableColumn<InventoryTransaction, Integer> QuantityCol;

    @FXML
    private TableColumn<InventoryTransaction, String> SKUCol;

    @FXML
    private TableColumn<InventoryTransaction, String> StaffCol;

    @FXML
    private TableColumn<InventoryTransaction, String> TimeCol;

    @FXML
    private TableColumn<InventoryTransaction, String> TypeCol;

    @FXML
    private Button clearBtn;

    @FXML
    private Label dateLabel;

    @FXML
    private ChoiceBox<String> filterBySection;

    @FXML
    private ChoiceBox<String> filterByType;

    @FXML
    private Button recordMovementBtn;

    @FXML
    private TextField searchBar;

    private final ObservableList<InventoryTransaction> allTransactions =
            FXCollections.observableArrayList();
    private FilteredList<InventoryTransaction> filteredTransactions;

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

        filteredTransactions = new FilteredList<InventoryTransaction>(
                allTransactions,
                transaction -> true
        );
        InventoryTransactionTable.setItems(filteredTransactions);

        searchBar.textProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );
        filterByType.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );
        filterBySection.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );

        loadTransactions();
    }

    private void setupTableColumns() {
        SKUCol.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getFormattedSku())
        );
        ItemNameCol.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getItemName())
        );
        DateCol.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getDate().toString())
        );
        TimeCol.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getTime()
                                .truncatedTo(ChronoUnit.SECONDS)
                                .toString()
                )
        );
        TypeCol.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getType())
        );
        QuantityCol.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<Integer>(data.getValue().getQuantity())
        );
        StaffCol.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getStaffName())
        );
        NoteCol.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getNote())
        );
    }

    private void setupFilters() {
        filterByType.getItems().setAll(
                ALL_TYPES,
                "Stock in",
                "Stock out"
        );
        filterByType.setValue(ALL_TYPES);

        filterBySection.getItems().clear();
        filterBySection.getItems().add(ALL_SECTIONS);
        loadSectionCodes();
        filterBySection.setValue(ALL_SECTIONS);
    }

    private void loadSectionCodes() {
        String sql = "SELECT code FROM gift_shop.\"section\" ORDER BY code";

        try {
            Connection con = DBConnection.getInstance().getConnection();

            try (PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    filterBySection.getItems().add(rs.getString("code").trim());
                }
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
            showError("Could not load the section filters.");
        }
    }

    private void loadTransactions() {
        String sql = "SELECT t.transaction_id, i.sku, i.name AS item_name, "
                + "t.transaction_date, t.transaction_time, t.\"type\"::text AS movement_type, "
                + "t.quantity_changed, sm.first_name || ' ' || sm.last_name AS staff_name, "
                + "COALESCE(t.note, '') AS note, COALESCE(s.code, '') AS section_code "
                + "FROM gift_shop.inventory_transaction t "
                + "JOIN gift_shop.item i ON i.item_id = t.item_id "
                + "JOIN gift_shop.staff_member sm ON sm.staff_id = t.staff_id "
                + "LEFT JOIN gift_shop.\"section-item\" si ON si.item_id = i.item_id "
                + "LEFT JOIN gift_shop.\"section\" s ON s.section_id = si.section_id "
                + "ORDER BY t.transaction_date DESC, t.transaction_time DESC, "
                + "t.transaction_id DESC";

        allTransactions.clear();

        try {
            Connection con = DBConnection.getInstance().getConnection();

            try (PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    allTransactions.add(new InventoryTransaction(
                            rs.getInt("transaction_id"),
                            rs.getString("sku"),
                            rs.getString("item_name"),
                            rs.getDate("transaction_date").toLocalDate(),
                            rs.getTime("transaction_time").toLocalTime(),
                            rs.getString("movement_type"),
                            rs.getInt("quantity_changed"),
                            rs.getString("staff_name"),
                            rs.getString("note"),
                            rs.getString("section_code")
                    ));
                }
            }

            applyFilters();

        } catch (SQLException exception) {
            exception.printStackTrace();
            showError("Could not load the inventory transactions.");
        }
    }

    private void applyFilters() {
        if (filteredTransactions == null) {
            return;
        }

        final String searchText = searchBar.getText() == null
                ? ""
                : searchBar.getText().trim().toLowerCase();
        final String normalizedSearch = normalizeSku(searchText);
        final String selectedType = filterByType.getValue();
        final String selectedSection = filterBySection.getValue();

        filteredTransactions.setPredicate(transaction -> {
            boolean matchesSearch = searchText.isEmpty()
                    || transaction.getItemName().toLowerCase().contains(searchText)
                    || transaction.getStaffName().toLowerCase().contains(searchText)
                    || normalizeSku(transaction.getSku()).contains(normalizedSearch);

            boolean matchesType = selectedType == null
                    || ALL_TYPES.equals(selectedType)
                    || selectedType.equals(transaction.getType());

            boolean matchesSection = selectedSection == null
                    || ALL_SECTIONS.equals(selectedSection)
                    || selectedSection.equals(transaction.getSectionCode());

            return matchesSearch && matchesType && matchesSection;
        });
    }

    private String normalizeSku(String value) {
        return value == null
                ? ""
                : value.replaceAll("[^A-Za-z0-9]", "").toLowerCase();
    }

    @FXML
    void clearFilters(ActionEvent event) {
        searchBar.clear();
        filterByType.setValue(ALL_TYPES);
        filterBySection.setValue(ALL_SECTIONS);
        applyFilters();
    }

    @FXML
    void openRecordMovementForm(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/recordMovement.fxml"
                    )
            );
            Parent root = loader.load();

            RecordMovementController controller = loader.getController();
            controller.setOnSaveCallback(this::loadTransactions);

            Stage stage = new Stage();
            stage.setTitle("Record movement");
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(recordMovementBtn.getScene().getWindow());
            stage.setResizable(false);
            stage.setScene(new Scene(root));
            stage.showAndWait();

        } catch (Exception exception) {
            exception.printStackTrace();
            showError("Could not open the Record movement form.");
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Inventory transactions");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
