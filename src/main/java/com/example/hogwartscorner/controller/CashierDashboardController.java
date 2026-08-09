package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.UserSession;
import com.example.hogwartscorner.report.SaleReportViewer;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class CashierDashboardController {

    private static final String SALES_THIS_WEEK = "This Week";
    private static final String SALES_THIS_MONTH = "This Month";
    private static final String SALES_THIS_YEAR = "This Year";

    private static final DateTimeFormatter HEADER_DATE_FORMAT =
            DateTimeFormatter.ofPattern(
                    "EEEE, dd MMMM yyyy",
                    Locale.ENGLISH
            );

    private static final DateTimeFormatter SALE_TIME_FORMAT =
            DateTimeFormatter.ofPattern(
                    "hh:mm a",
                    Locale.ENGLISH
            );

    @FXML
    private BorderPane cashierDashboardRoot;

    @FXML
    private BarChart<String, Number> cashierSalesChart;

    @FXML
    private TableColumn<RecentSaleRow, String> customerColumn;

    @FXML
    private Label dateLabel;

    @FXML
    private TableColumn<RecentSaleRow, Integer> invoiceColumn;

    @FXML
    private Label itemsSoldLabel;

    @FXML
    private Label lastSaleLabel;

    @FXML
    private Label noSalesMessage;

    @FXML
    private TableColumn<RecentSaleRow, String> paymentColumn;

    @FXML
    private Label recentSalesMessage;

    @FXML
    private TableView<RecentSaleRow> recentSalesTable;

    @FXML
    private Label salesChartTitle;

    @FXML
    private ChoiceBox<String> salesPeriodChoice;

    @FXML
    private TableColumn<RecentSaleRow, String> timeColumn;

    @FXML
    private Label todayRevenueLabel;

    @FXML
    private Label todaySalesLabel;

    @FXML
    private TableColumn<RecentSaleRow, String> totalColumn;

    @FXML
    private Label welcomeUser;

    private int cashierId = -1;

    @FXML
    public void initialize() {
        setupCurrentCashier();
        setupHeader();
        setupRecentSalesTable();
        setupChart();
        setupFilters();

        if (cashierId <= 0) {
            showUnavailableState();
            return;
        }

        loadTodaySummary();
        loadRecentSales();
        loadSalesChart();
    }

    private void setupCurrentCashier() {
        UserSession currentUser = UserSession.getCurrentUser();

        if (currentUser != null
                && "cashier".equalsIgnoreCase(currentUser.getRole())) {
            cashierId = currentUser.getStaffId();
        }
    }

    private void setupHeader() {
        UserSession currentUser = UserSession.getCurrentUser();
        String firstName = currentUser == null
                ? ""
                : currentUser.getFirstName();

        welcomeUser.setText(
                firstName == null || firstName.isBlank()
                        ? "Welcome back"
                        : "Welcome back, " + firstName
        );

        dateLabel.setText(LocalDate.now().format(HEADER_DATE_FORMAT));
    }

    private void setupRecentSalesTable() {
        invoiceColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getSaleId()
                )
        );

        customerColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getCustomerName()
                )
        );

        paymentColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getPaymentMethod()
                )
        );

        totalColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getFormattedTotal()
                )
        );

        timeColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getFormattedTime()
                )
        );

        invoiceColumn.setStyle("-fx-alignment: CENTER;");
        paymentColumn.setStyle("-fx-alignment: CENTER;");
        totalColumn.setStyle("-fx-alignment: CENTER-RIGHT;");
        timeColumn.setStyle("-fx-alignment: CENTER;");

        recentSalesTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        recentSalesTable.setRowFactory(table -> {
            TableRow<RecentSaleRow> row = new TableRow<>();

            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2
                        && !row.isEmpty()
                        && row.getItem() != null) {
                    SaleReportViewer.show(
                            row.getItem().getSaleId(),
                            0
                    );
                }
            });

            return row;
        });
    }

    private void setupChart() {
        cashierSalesChart.setAnimated(false);
        cashierSalesChart.setLegendVisible(false);
        cashierSalesChart.setCategoryGap(12.0);
        cashierSalesChart.setBarGap(2.0);
        cashierSalesChart.getStyleClass().add("dashboard-bar-chart");

        salesPeriodChoice.getStyleClass().add("dashboard-choice");
        setMessage(noSalesMessage, "No sales yet!", false);
    }

    private void setupFilters() {
        salesPeriodChoice.getItems().setAll(
                SALES_THIS_WEEK,
                SALES_THIS_MONTH,
                SALES_THIS_YEAR
        );
        salesPeriodChoice.setValue(SALES_THIS_WEEK);

        salesPeriodChoice.valueProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (cashierId > 0) {
                        loadSalesChart();
                    }
                }
        );
    }

    private void loadTodaySummary() {
        String sql =
                "WITH cashier_sales AS (" +
                        " SELECT s.sale_id," +
                        "        s.sale_time," +
                        "        s.redeemed_points," +
                        "        COALESCE(SUM(si.unit_price * si.quantity), 0)" +
                        "        AS subtotal," +
                        "        COALESCE(SUM(si.quantity), 0) AS items_sold" +
                        " FROM gift_shop.sale s" +
                        " LEFT JOIN gift_shop.sale_item si" +
                        "        ON si.sale_id = s.sale_id" +
                        " WHERE s.cashier_id = ?" +
                        "   AND s.sale_date = CURRENT_DATE" +
                        " GROUP BY s.sale_id, s.sale_time, s.redeemed_points" +
                        ")" +
                        " SELECT COUNT(*) AS today_sales," +
                        "        COALESCE(SUM(GREATEST(" +
                        "            subtotal - (redeemed_points * 0.05), 0" +
                        "        )), 0) AS today_revenue," +
                        "        COALESCE(SUM(items_sold), 0) AS items_sold," +
                        "        COALESCE((" +
                        "            SELECT GREATEST(" +
                        "                subtotal - (redeemed_points * 0.05), 0" +
                        "            )" +
                        "            FROM cashier_sales" +
                        "            ORDER BY sale_time DESC, sale_id DESC" +
                        "            LIMIT 1" +
                        "        ), 0) AS last_sale_total" +
                        " FROM cashier_sales";

        try (Connection connection =
                     DBConnection.getInstance().getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, cashierId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    todaySalesLabel.setText(
                            String.valueOf(
                                    resultSet.getLong("today_sales")
                            )
                    );

                    todayRevenueLabel.setText(
                            formatMoney(
                                    resultSet.getBigDecimal("today_revenue")
                            )
                    );

                    itemsSoldLabel.setText(
                            String.valueOf(
                                    resultSet.getLong("items_sold")
                            )
                    );

                    lastSaleLabel.setText(
                            formatMoney(
                                    resultSet.getBigDecimal("last_sale_total")
                            )
                    );
                }
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
            todaySalesLabel.setText("--");
            todayRevenueLabel.setText("--");
            itemsSoldLabel.setText("--");
            lastSaleLabel.setText("--");
        }
    }

    private void loadRecentSales() {
        String sql =
                "WITH sale_totals AS (" +
                        " SELECT sale_id," +
                        "        SUM(unit_price * quantity) AS subtotal" +
                        " FROM gift_shop.sale_item" +
                        " GROUP BY sale_id" +
                        ")" +
                        " SELECT s.sale_id," +
                        "        COALESCE(" +
                        "            NULLIF(TRIM(c.first_name || ' ' || c.last_name), '')," +
                        "            'Guest'" +
                        "        ) AS customer_name," +
                        "        s.payment_method::text AS payment_method," +
                        "        s.sale_time," +
                        "        GREATEST(" +
                        "            COALESCE(totals.subtotal, 0)" +
                        "            - (s.redeemed_points * 0.05)," +
                        "            0" +
                        "        ) AS total" +
                        " FROM gift_shop.sale s" +
                        " LEFT JOIN sale_totals totals" +
                        "        ON totals.sale_id = s.sale_id" +
                        " LEFT JOIN gift_shop.\"customer-sale\" customer_sale" +
                        "        ON customer_sale.sale_id = s.sale_id" +
                        " LEFT JOIN gift_shop.customer c" +
                        "        ON c.customer_id = customer_sale.customer_id" +
                        " WHERE s.cashier_id = ?" +
                        " ORDER BY s.sale_date DESC," +
                        "          s.sale_time DESC," +
                        "          s.sale_id DESC" +
                        " LIMIT 8";

        recentSalesTable.getItems().clear();
        recentSalesMessage.setText("No sales yet");

        try (Connection connection =
                     DBConnection.getInstance().getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, cashierId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    Time saleTimeValue = resultSet.getTime("sale_time");
                    LocalTime saleTime = saleTimeValue == null
                            ? null
                            : saleTimeValue.toLocalTime();

                    recentSalesTable.getItems().add(
                            new RecentSaleRow(
                                    resultSet.getInt("sale_id"),
                                    resultSet.getString("customer_name"),
                                    formatPaymentMethod(
                                            resultSet.getString("payment_method")
                                    ),
                                    moneyValue(
                                            resultSet.getBigDecimal("total")
                                    ),
                                    saleTime
                            )
                    );
                }
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
            recentSalesTable.getItems().clear();
            recentSalesMessage.setText("Could not load recent sales");
        }
    }

    private void loadSalesChart() {
        String selectedPeriod = salesPeriodChoice.getValue();
        DateRange range = getSalesRange(selectedPeriod);
        Map<LocalDate, BigDecimal> databaseValues =
                loadDailyCashierRevenue(range);

        updateSalesChartTitle(selectedPeriod);

        if (databaseValues == null) {
            cashierSalesChart.getData().clear();
            cashierSalesChart.setVisible(false);
            cashierSalesChart.setManaged(false);
            setMessage(
                    noSalesMessage,
                    "Could not load sales data",
                    true
            );
            return;
        }

        LinkedHashMap<String, BigDecimal> chartValues =
                createChartValues(
                        selectedPeriod,
                        range,
                        databaseValues
                );

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        BigDecimal totalRevenue = BigDecimal.ZERO;

        for (Map.Entry<String, BigDecimal> entry
                : chartValues.entrySet()) {
            BigDecimal value = moneyValue(entry.getValue());
            totalRevenue = totalRevenue.add(value);

            XYChart.Data<String, Number> data =
                    new XYChart.Data<>(entry.getKey(), value);

            installBarTooltip(
                    data,
                    entry.getKey(),
                    value
            );
            series.getData().add(data);
        }

        cashierSalesChart.getData().setAll(series);

        boolean hasData =
                totalRevenue.compareTo(BigDecimal.ZERO) > 0;

        cashierSalesChart.setVisible(hasData);
        cashierSalesChart.setManaged(hasData);
        setMessage(noSalesMessage, "No sales yet!", !hasData);
    }

    private Map<LocalDate, BigDecimal> loadDailyCashierRevenue(
            DateRange range
    ) {
        String sql =
                "WITH sale_totals AS (" +
                        " SELECT sale_id," +
                        "        SUM(unit_price * quantity) AS subtotal" +
                        " FROM gift_shop.sale_item" +
                        " GROUP BY sale_id" +
                        ")" +
                        " SELECT s.sale_date," +
                        "        SUM(GREATEST(" +
                        "            COALESCE(totals.subtotal, 0)" +
                        "            - (s.redeemed_points * 0.05)," +
                        "            0" +
                        "        )) AS revenue" +
                        " FROM gift_shop.sale s" +
                        " LEFT JOIN sale_totals totals" +
                        "        ON totals.sale_id = s.sale_id" +
                        " WHERE s.cashier_id = ?" +
                        "   AND s.sale_date >= ?" +
                        "   AND s.sale_date < ?" +
                        " GROUP BY s.sale_date" +
                        " ORDER BY s.sale_date";

        Map<LocalDate, BigDecimal> values = new LinkedHashMap<>();

        try (Connection connection =
                     DBConnection.getInstance().getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, cashierId);
            statement.setDate(2, Date.valueOf(range.start()));
            statement.setDate(3, Date.valueOf(range.endExclusive()));

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    values.put(
                            resultSet.getDate("sale_date").toLocalDate(),
                            moneyValue(
                                    resultSet.getBigDecimal("revenue")
                            )
                    );
                }
            }

            return values;

        } catch (SQLException exception) {
            exception.printStackTrace();
            return null;
        }
    }

    private LinkedHashMap<String, BigDecimal> createChartValues(
            String selectedPeriod,
            DateRange range,
            Map<LocalDate, BigDecimal> databaseValues
    ) {
        LinkedHashMap<String, BigDecimal> values =
                new LinkedHashMap<>();

        if (SALES_THIS_YEAR.equals(selectedPeriod)) {
            for (Month month : Month.values()) {
                String label = month.getDisplayName(
                        TextStyle.SHORT,
                        Locale.ENGLISH
                );
                values.put(label, BigDecimal.ZERO);
            }

            for (Map.Entry<LocalDate, BigDecimal> entry
                    : databaseValues.entrySet()) {
                String label = entry.getKey()
                        .getMonth()
                        .getDisplayName(
                                TextStyle.SHORT,
                                Locale.ENGLISH
                        );

                values.merge(
                        label,
                        entry.getValue(),
                        BigDecimal::add
                );
            }

            return values;
        }

        DateTimeFormatter weeklyLabelFormat =
                DateTimeFormatter.ofPattern(
                        "EEE dd",
                        Locale.ENGLISH
                );

        for (LocalDate date = range.start();
             date.isBefore(range.endExclusive());
             date = date.plusDays(1)) {

            String label = SALES_THIS_WEEK.equals(selectedPeriod)
                    ? date.format(weeklyLabelFormat)
                    : String.valueOf(date.getDayOfMonth());

            values.put(
                    label,
                    databaseValues.getOrDefault(
                            date,
                            BigDecimal.ZERO
                    )
            );
        }

        return values;
    }

    private DateRange getSalesRange(String selectedPeriod) {
        LocalDate today = LocalDate.now();

        if (SALES_THIS_MONTH.equals(selectedPeriod)) {
            LocalDate start = today.withDayOfMonth(1);
            return new DateRange(start, start.plusMonths(1));
        }

        if (SALES_THIS_YEAR.equals(selectedPeriod)) {
            LocalDate start = today.withDayOfYear(1);
            return new DateRange(start, start.plusYears(1));
        }

        LocalDate start = today.with(
                TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY)
        );
        return new DateRange(start, start.plusDays(7));
    }

    private void updateSalesChartTitle(String selectedPeriod) {
        if (SALES_THIS_MONTH.equals(selectedPeriod)) {
            salesChartTitle.setText("My Sales for This Month");
        } else if (SALES_THIS_YEAR.equals(selectedPeriod)) {
            salesChartTitle.setText("My Sales for This Year");
        } else {
            salesChartTitle.setText("My Sales for This Week");
        }
    }

    @FXML
    private void openNewSale(ActionEvent event) {
        if (cashierDashboardRoot.getScene() != null) {
            Node processSaleNode = cashierDashboardRoot
                    .getScene()
                    .lookup("#processSaleBtn");

            if (processSaleNode instanceof ToggleButton) {
                ((ToggleButton) processSaleNode).fire();
                return;
            }
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/ProcessSale.fxml"
                    )
            );
            Parent processSaleView = loader.load();

            Parent parent = cashierDashboardRoot.getParent();
            if (parent instanceof Pane) {
                ((Pane) parent).getChildren().setAll(processSaleView);
            }
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    private void showUnavailableState() {
        todaySalesLabel.setText("--");
        todayRevenueLabel.setText("--");
        itemsSoldLabel.setText("--");
        lastSaleLabel.setText("--");

        recentSalesTable.getItems().clear();
        recentSalesMessage.setText("Cashier session is unavailable");

        cashierSalesChart.getData().clear();
        cashierSalesChart.setVisible(false);
        cashierSalesChart.setManaged(false);
        setMessage(
                noSalesMessage,
                "Cashier session is unavailable",
                true
        );
    }

    private void installBarTooltip(
            XYChart.Data<String, Number> data,
            String category,
            BigDecimal value
    ) {
        data.nodeProperty().addListener(
                (observable, oldNode, newNode) -> {
                    if (newNode != null) {
                        Tooltip.install(
                                newNode,
                                new Tooltip(
                                        category + "\n" + formatMoney(value)
                                )
                        );
                    }
                }
        );
    }

    private void setMessage(
            Label label,
            String text,
            boolean show
    ) {
        label.setText(text);
        label.setVisible(show);
        label.setManaged(show);
    }

    private String formatPaymentMethod(String paymentMethod) {
        if (paymentMethod == null || paymentMethod.isBlank()) {
            return "";
        }

        return Character.toUpperCase(paymentMethod.charAt(0))
                + paymentMethod.substring(1).toLowerCase(Locale.ENGLISH);
    }

    private BigDecimal moneyValue(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(
                    2,
                    RoundingMode.HALF_UP
            );
        }

        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private String formatMoney(BigDecimal value) {
        return String.format(
                Locale.US,
                "%,.2f ₪",
                moneyValue(value)
        );
    }

    private record DateRange(
            LocalDate start,
            LocalDate endExclusive
    ) {
    }

    public static final class RecentSaleRow {

        private final int saleId;
        private final String customerName;
        private final String paymentMethod;
        private final BigDecimal total;
        private final LocalTime saleTime;

        public RecentSaleRow(
                int saleId,
                String customerName,
                String paymentMethod,
                BigDecimal total,
                LocalTime saleTime
        ) {
            this.saleId = saleId;
            this.customerName = customerName == null
                    ? "Guest"
                    : customerName;
            this.paymentMethod = paymentMethod == null
                    ? ""
                    : paymentMethod;
            this.total = total == null
                    ? BigDecimal.ZERO
                    : total;
            this.saleTime = saleTime;
        }

        public int getSaleId() {
            return saleId;
        }

        public String getCustomerName() {
            return customerName;
        }

        public String getPaymentMethod() {
            return paymentMethod;
        }

        public String getFormattedTotal() {
            return String.format(
                    Locale.US,
                    "%,.2f ₪",
                    total.setScale(2, RoundingMode.HALF_UP)
            );
        }

        public String getFormattedTime() {
            return saleTime == null
                    ? ""
                    : saleTime.format(SALE_TIME_FORMAT);
        }
    }
}
