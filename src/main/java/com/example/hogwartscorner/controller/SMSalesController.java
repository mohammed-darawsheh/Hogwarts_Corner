package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.UserSession;
import com.example.hogwartscorner.model.Sale;
import com.example.hogwartscorner.report.SaleReportViewer;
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
import javafx.scene.control.Tooltip;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;

public class SMSalesController {

    private static final String ALL_DATES = "All Dates";
    private static final String TODAY = "Today";
    private static final String THIS_WEEK = "This Week";
    private static final String THIS_MONTH = "This Month";

    @FXML
    private TableColumn<Sale, Void> ActionCol;

    @FXML
    private TableColumn<Sale, String> CashierCol;

    @FXML
    private TableColumn<Sale, String> CustomerCol;

    @FXML
    private TableColumn<Sale, LocalDate> DateCol;

    @FXML
    private TableColumn<Sale, BigDecimal> DiscountCol;

    @FXML
    private TableColumn<Sale, Integer> IDCol;

    @FXML
    private TableView<Sale> ItemTable;

    @FXML
    private TableColumn<Sale, String> PaymentCol;

    @FXML
    private TableColumn<Sale, LocalTime> TimeCol;

    @FXML
    private TableColumn<Sale, BigDecimal> TotalCol;

    @FXML
    private Button clearBtn;

    @FXML
    private Label dateLabel;

    @FXML
    private ChoiceBox<String> filterByDate;

    @FXML
    private TextField searchBar;

    private final ObservableList<Sale> allSales =
            FXCollections.observableArrayList();

    private final FilteredList<Sale> filteredSales =
            new FilteredList<>(allSales);

    @FXML
    public void initialize() {
        LocalDate today = LocalDate.now();

        dateLabel.setText(
                today.format(
                        DateTimeFormatter.ofPattern(
                                "EEEE, dd MMMM yyyy"
                        )
                )
        );

        setupTableColumns();
        setupDateFilter();
        loadSales();

        searchBar.textProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );

        filterByDate.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );
    }

    private void setupTableColumns() {
        IDCol.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getSaleId()
                )
        );

        DateCol.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getSaleDate()
                )
        );

        TimeCol.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getSaleTime()
                )
        );

        CashierCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getCashierName()
                )
        );

        CustomerCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getCustomerName()
                )
        );

        PaymentCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getPaymentMethod()
                )
        );

        DiscountCol.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getDiscount()
                )
        );

        TotalCol.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getTotal()
                )
        );

        ItemTable.setItems(filteredSales);
        ItemTable.setPlaceholder(new Label("No sales found"));
        setupActionColumn();
    }

    private void setupActionColumn() {
        ActionCol.setSortable(false);
        ActionCol.setReorderable(false);

        ActionCol.setCellFactory(column -> new TableCell<>() {
            private final Button reportButton = createReportButton();

            {
                reportButton.setOnAction(event -> {
                    Sale sale = getTableRow().getItem();
                    UserSession currentUser = UserSession.getCurrentUser();

                    if (sale != null && currentUser != null) {
                        SaleReportViewer.show(
                                sale.getSaleId(),
                                currentUser.getStaffId()
                        );
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : reportButton);
                setAlignment(Pos.CENTER);
            }
        });
    }

    private Button createReportButton() {
        Button button = new Button("!");
        button.setMinSize(28, 28);
        button.setPrefSize(28, 28);
        button.setMaxSize(28, 28);
        button.setTooltip(new Tooltip("View section sale report"));
        button.setStyle(
                "-fx-background-color: #422717;" +
                        "-fx-text-fill: #EEDC82;" +
                        "-fx-background-radius: 50;" +
                        "-fx-border-radius: 50;" +
                        "-fx-font-size: 14px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 0;" +
                        "-fx-cursor: hand;"
        );
        return button;
    }

    private void setupDateFilter() {
        filterByDate.getItems().setAll(
                ALL_DATES,
                TODAY,
                THIS_WEEK,
                THIS_MONTH
        );

        filterByDate.setValue(ALL_DATES);
    }

    private void loadSales() {
        allSales.clear();

        UserSession currentUser = UserSession.getCurrentUser();

        if (currentUser == null) {
            ItemTable.setPlaceholder(
                    new Label("No logged-in user found")
            );
            applyFilters();
            return;
        }

        String sql =
                "SELECT s.sale_id, s.sale_date, s.sale_time, " +
                        "sm.first_name || ' ' || sm.last_name AS cashier_name, " +
                        "COALESCE(c.first_name || ' ' || c.last_name, 'Guest') " +
                        "AS customer_name, " +
                        "s.payment_method, s.redeemed_points, " +
                        "section_total.section_subtotal, " +
                        "invoice_total.invoice_subtotal " +

                        "FROM gift_shop.sale s " +

                        "JOIN gift_shop.staff_member sm " +
                        "ON sm.staff_id = s.cashier_id " +

                        "LEFT JOIN gift_shop.\"customer-sale\" cs " +
                        "ON cs.sale_id = s.sale_id " +

                        "LEFT JOIN gift_shop.customer c " +
                        "ON c.customer_id = cs.customer_id " +

                        "JOIN (" +
                        "SELECT si.sale_id, " +
                        "SUM(si.unit_price * si.quantity) AS section_subtotal " +
                        "FROM gift_shop.sale_item si " +
                        "JOIN gift_shop.\"section-item\" sec_item " +
                        "ON sec_item.item_id = si.item_id " +
                        "JOIN gift_shop.\"manager-section\" ms " +
                        "ON ms.section_id = sec_item.section_id " +
                        "WHERE ms.manager_id = ? " +
                        "GROUP BY si.sale_id" +
                        ") section_total " +
                        "ON section_total.sale_id = s.sale_id " +

                        "JOIN (" +
                        "SELECT sale_id, " +
                        "SUM(unit_price * quantity) AS invoice_subtotal " +
                        "FROM gift_shop.sale_item " +
                        "GROUP BY sale_id" +
                        ") invoice_total " +
                        "ON invoice_total.sale_id = s.sale_id " +

                        "ORDER BY s.sale_date DESC, " +
                        "s.sale_time DESC, s.sale_id DESC";

        try (Connection con =
                     DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, currentUser.getStaffId());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal sectionSubtotal =
                            rs.getBigDecimal("section_subtotal");

                    BigDecimal invoiceSubtotal =
                            rs.getBigDecimal("invoice_subtotal");

                    BigDecimal invoiceDiscount =
                            BigDecimal.valueOf(
                                            rs.getInt("redeemed_points")
                                    )
                                    .multiply(new BigDecimal("0.05"));

                    BigDecimal sectionDiscount =
                            calculateSectionDiscount(
                                    sectionSubtotal,
                                    invoiceSubtotal,
                                    invoiceDiscount
                            );

                    BigDecimal sectionTotal =
                            sectionSubtotal
                                    .subtract(sectionDiscount)
                                    .max(BigDecimal.ZERO)
                                    .setScale(
                                            2,
                                            RoundingMode.HALF_UP
                                    );

                    allSales.add(
                            new Sale(
                                    rs.getInt("sale_id"),
                                    rs.getDate("sale_date")
                                            .toLocalDate(),
                                    rs.getTime("sale_time")
                                            .toLocalTime(),
                                    rs.getString("cashier_name"),
                                    rs.getString("customer_name"),
                                    formatPayment(
                                            rs.getString(
                                                    "payment_method"
                                            )
                                    ),
                                    sectionDiscount,
                                    sectionTotal
                            )
                    );
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();

            ItemTable.setPlaceholder(
                    new Label("Could not load section sales")
            );
        }

        applyFilters();
    }

    private BigDecimal calculateSectionDiscount(
            BigDecimal sectionSubtotal,
            BigDecimal invoiceSubtotal,
            BigDecimal invoiceDiscount
    ) {
        if (sectionSubtotal == null
                || invoiceSubtotal == null
                || invoiceSubtotal.compareTo(BigDecimal.ZERO) <= 0
                || invoiceDiscount.compareTo(BigDecimal.ZERO) <= 0) {

            return BigDecimal.ZERO.setScale(2);
        }

        BigDecimal sectionRatio =
                sectionSubtotal.divide(
                        invoiceSubtotal,
                        10,
                        RoundingMode.HALF_UP
                );

        BigDecimal sectionDiscount =
                invoiceDiscount
                        .multiply(sectionRatio)
                        .setScale(2, RoundingMode.HALF_UP);

        if (sectionDiscount.compareTo(sectionSubtotal) > 0) {
            sectionDiscount = sectionSubtotal;
        }

        return sectionDiscount.setScale(
                2,
                RoundingMode.HALF_UP
        );
    }

    private void applyFilters() {
        String searchText = searchBar.getText() == null
                ? ""
                : searchBar.getText().trim().toLowerCase();

        String selectedDate = filterByDate.getValue();
        LocalDate today = LocalDate.now();

        filteredSales.setPredicate(sale -> {
            boolean matchesSearch =
                    searchText.isEmpty()
                            || String.valueOf(sale.getSaleId())
                            .contains(searchText)
                            || sale.getCustomerName()
                            .toLowerCase()
                            .contains(searchText)
                            || sale.getCashierName()
                            .toLowerCase()
                            .contains(searchText);

            boolean matchesDate = matchesDateFilter(
                    sale.getSaleDate(),
                    selectedDate,
                    today
            );

            return matchesSearch && matchesDate;
        });
    }

    private boolean matchesDateFilter(
            LocalDate saleDate,
            String selectedDate,
            LocalDate today
    ) {
        if (selectedDate == null
                || ALL_DATES.equals(selectedDate)) {

            return true;
        }

        if (TODAY.equals(selectedDate)) {
            return saleDate.equals(today);
        }

        if (THIS_WEEK.equals(selectedDate)) {
            LocalDate startOfWeek = today.with(
                    TemporalAdjusters.previousOrSame(
                            DayOfWeek.SATURDAY
                    )
            );

            LocalDate endOfWeek = startOfWeek.plusDays(6);

            return !saleDate.isBefore(startOfWeek)
                    && !saleDate.isAfter(endOfWeek);
        }

        if (THIS_MONTH.equals(selectedDate)) {
            return saleDate.getYear() == today.getYear()
                    && saleDate.getMonth() == today.getMonth();
        }

        return true;
    }

    private String formatPayment(String paymentMethod) {
        if (paymentMethod == null || paymentMethod.isEmpty()) {
            return "";
        }

        return paymentMethod.substring(0, 1).toUpperCase()
                + paymentMethod.substring(1).toLowerCase();
    }

    @FXML
    private void clearFilters(ActionEvent event) {
        searchBar.clear();
        filterByDate.setValue(ALL_DATES);
        applyFilters();
    }
}