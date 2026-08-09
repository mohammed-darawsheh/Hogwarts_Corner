package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.UserSession;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class SMDashboardController {

    private static final String SALES_THIS_WEEK = "This Week";
    private static final String SALES_THIS_MONTH = "This Month";
    private static final String SALES_THIS_YEAR = "This Year";

    private final ObservableList<StockAlertRow> stockAlertRows =
            FXCollections.observableArrayList();

    private Integer sectionId;
    private String sectionName;
    private String sectionCode;

    @FXML
    private Label activeItemsNumber;

    @FXML
    private TableColumn<StockAlertRow, String> alertNameColumn;

    @FXML
    private TableColumn<StockAlertRow, Number> alertStockColumn;

    @FXML
    private TableColumn<StockAlertRow, String> alertStatusColumn;

    @FXML
    private TableColumn<StockAlertRow, Number> alertThresholdColumn;

    @FXML
    private TableColumn<StockAlertRow, String> alertSkuColumn;

    @FXML
    private VBox bestSellingItemsBox;

    @FXML
    private Label dateLabel;

    @FXML
    private Button manageItemsButton;

    @FXML
    private Label monthlySalesLabel;

    @FXML
    private Label noSalesMessage;

    @FXML
    private Label revenueLabel;

    @FXML
    private ChoiceBox<String> salesPeriodChoice;

    @FXML
    private Label salesChartTitle;

    @FXML
    private Label sectionNameLabel;

    @FXML
    private BarChart<String, Number> sectionSalesChart;

    @FXML
    private Label stockAlertsNumber;

    @FXML
    private TableView<StockAlertRow> stockAlertsTable;

    @FXML
    private Label stockTableMessage;

    @FXML
    private Label welcomeUser;

    @FXML
    public void initialize() {
        setupHeader();
        setupStockAlertsTable();
        setupSalesChart();
        setupSalesPeriodChoice();

        if (loadManagedSection()) {
            //showSectionHeader();
            loadSummaryCards();
            loadStockAlerts();
            loadSectionSalesChart();
            loadBestSellingItems();
        } else {
            showNoSectionState();
        }

        salesPeriodChoice.valueProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (sectionId != null && newValue != null) {
                        loadSectionSalesChart();
                    }
                }
        );
    }

    private void setupHeader() {
        UserSession user = UserSession.getCurrentUser();
        String firstName = user == null ? "" : safeText(user.getFirstName());

        welcomeUser.setText(firstName.isBlank()
                ? "Welcome back"
                : "Welcome back, " + firstName);

        dateLabel.setText(
                LocalDate.now().format(
                        DateTimeFormatter.ofPattern(
                                "EEEE, dd MMMM yyyy",
                                Locale.ENGLISH
                        )
                )
        );
    }

    private void setupStockAlertsTable() {
        alertSkuColumn.setCellValueFactory(
                data -> new ReadOnlyStringWrapper(data.getValue().getSku())
        );
        alertNameColumn.setCellValueFactory(
                data -> new ReadOnlyStringWrapper(data.getValue().getItemName())
        );
        alertStockColumn.setCellValueFactory(
                data -> new ReadOnlyIntegerWrapper(data.getValue().getStock())
        );
        alertThresholdColumn.setCellValueFactory(
                data -> new ReadOnlyIntegerWrapper(data.getValue().getThreshold())
        );
        alertStatusColumn.setCellValueFactory(
                data -> new ReadOnlyStringWrapper(data.getValue().getStatus())
        );

        alertStockColumn.setStyle("-fx-alignment: CENTER;");
        alertThresholdColumn.setStyle("-fx-alignment: CENTER;");

        alertStatusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);

                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                    return;
                }

                setText(status);

                if ("Out of Stock".equals(status)) {
                    setStyle(
                            "-fx-alignment: CENTER;" +
                                    "-fx-font-weight: bold;" +
                                    "-fx-text-fill: #B42318;"
                    );
                } else {
                    setStyle(
                            "-fx-alignment: CENTER;" +
                                    "-fx-font-weight: bold;" +
                                    "-fx-text-fill: #C97818;"
                    );
                }
            }
        });

        stockAlertsTable.setItems(stockAlertRows);
        stockAlertsTable.setFixedCellSize(31.0);
        stockAlertsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void setupSalesChart() {
        sectionSalesChart.setAnimated(false);
        sectionSalesChart.setLegendVisible(false);
        sectionSalesChart.setCategoryGap(12.0);
        sectionSalesChart.setBarGap(2.0);
        sectionSalesChart.getStyleClass().add("dashboard-bar-chart");

        salesPeriodChoice.getStyleClass().add("dashboard-choice");
        setMessage(noSalesMessage, "No sales yet!", false);
    }

    private void setupSalesPeriodChoice() {
        salesPeriodChoice.getItems().setAll(
                SALES_THIS_WEEK,
                SALES_THIS_MONTH,
                SALES_THIS_YEAR
        );
        salesPeriodChoice.setValue(SALES_THIS_WEEK);
    }

    private boolean loadManagedSection() {
        UserSession user = UserSession.getCurrentUser();

        if (user == null) {
            return false;
        }

        String sql =
                "SELECT sec.section_id," +
                        "       TRIM(sec.code) AS section_code," +
                        "       sec.name AS section_name" +
                        " FROM gift_shop.\"manager-section\" ms" +
                        " JOIN gift_shop.section_manager sm" +
                        "      ON sm.manager_id = ms.manager_id" +
                        " JOIN gift_shop.\"section\" sec" +
                        "      ON sec.section_id = ms.section_id" +
                        " WHERE sm.staff_id = ?" +
                        " LIMIT 1";

        try (Connection connection = DBConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, user.getStaffId());

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    sectionId = resultSet.getInt("section_id");
                    sectionCode = safeText(resultSet.getString("section_code"));
                    sectionName = safeText(resultSet.getString("section_name"));
                    return true;
                }
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
        }

        sectionId = null;
        sectionCode = "";
        sectionName = "";
        return false;
    }


    private void loadSummaryCards() {
        loadItemSummary();
        loadMonthlySalesSummary();
    }

    private void loadItemSummary() {
        String sql =
                "SELECT " +
                        " COUNT(*) FILTER (WHERE i.item_state = 'ACTIVE') AS active_items," +
                        " COUNT(*) FILTER (" +
                        "     WHERE i.item_state = 'ACTIVE'" +
                        "       AND (i.stock_quantity = 0" +
                        "            OR i.stock_quantity <= i.low_stock_threshold)" +
                        " ) AS stock_alerts" +
                        " FROM gift_shop.\"section-item\" section_item" +
                        " JOIN gift_shop.item i" +
                        "      ON i.item_id = section_item.item_id" +
                        " WHERE section_item.section_id = ?";

        try (Connection connection = DBConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, sectionId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    activeItemsNumber.setText(
                            String.valueOf(resultSet.getLong("active_items"))
                    );
                    stockAlertsNumber.setText(
                            String.valueOf(resultSet.getLong("stock_alerts"))
                    );
                }
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
            activeItemsNumber.setText("--");
            stockAlertsNumber.setText("--");
        }
    }

    private void loadMonthlySalesSummary() {
        LocalDate monthStart = LocalDate.now().withDayOfMonth(1);
        LocalDate nextMonth = monthStart.plusMonths(1);

        String sql =
                "WITH sale_totals AS (" +
                        " SELECT sale_id," +
                        "        SUM(unit_price * quantity) AS subtotal" +
                        " FROM gift_shop.sale_item" +
                        " GROUP BY sale_id" +
                        "), section_sales AS (" +
                        " SELECT s.sale_id," +
                        "        SUM(si.unit_price * si.quantity) AS section_gross" +
                        " FROM gift_shop.sale s" +
                        " JOIN gift_shop.sale_item si" +
                        "      ON si.sale_id = s.sale_id" +
                        " JOIN gift_shop.\"section-item\" section_item" +
                        "      ON section_item.item_id = si.item_id" +
                        " WHERE section_item.section_id = ?" +
                        "   AND s.sale_date >= ?" +
                        "   AND s.sale_date < ?" +
                        " GROUP BY s.sale_id" +
                        ")" +
                        " SELECT COUNT(*) AS monthly_sales," +
                        "        COALESCE(SUM(" +
                        "            CASE WHEN totals.subtotal > 0 THEN" +
                        "                section_sales.section_gross" +
                        "                * GREATEST(" +
                        "                    totals.subtotal - (s.redeemed_points * 0.05)," +
                        "                    0" +
                        "                  ) / totals.subtotal" +
                        "            ELSE 0 END" +
                        "        ), 0) AS monthly_revenue" +
                        " FROM section_sales" +
                        " JOIN gift_shop.sale s" +
                        "      ON s.sale_id = section_sales.sale_id" +
                        " JOIN sale_totals totals" +
                        "      ON totals.sale_id = section_sales.sale_id";

        try (Connection connection = DBConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, sectionId);
            statement.setDate(2, Date.valueOf(monthStart));
            statement.setDate(3, Date.valueOf(nextMonth));

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    monthlySalesLabel.setText(
                            String.valueOf(resultSet.getLong("monthly_sales"))
                    );
                    revenueLabel.setText(
                            formatMoney(resultSet.getBigDecimal("monthly_revenue"))
                    );
                }
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
            monthlySalesLabel.setText("--");
            revenueLabel.setText("--");
        }
    }

    private void loadStockAlerts() {
        String sql =
                "SELECT TRIM(i.sku) AS sku," +
                        "       i.name AS item_name," +
                        "       i.stock_quantity," +
                        "       i.low_stock_threshold," +
                        "       CASE" +
                        "           WHEN i.stock_quantity = 0 THEN 'Out of Stock'" +
                        "           ELSE 'Low Stock'" +
                        "       END AS stock_status" +
                        " FROM gift_shop.\"section-item\" section_item" +
                        " JOIN gift_shop.item i" +
                        "      ON i.item_id = section_item.item_id" +
                        " WHERE section_item.section_id = ?" +
                        "   AND i.item_state = 'ACTIVE'" +
                        "   AND (i.stock_quantity = 0" +
                        "        OR i.stock_quantity <= i.low_stock_threshold)" +
                        " ORDER BY CASE WHEN i.stock_quantity = 0 THEN 0 ELSE 1 END," +
                        "          i.stock_quantity," +
                        "          i.name";

        stockAlertRows.clear();
        stockTableMessage.setText("No stock alerts");

        try (Connection connection = DBConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, sectionId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    stockAlertRows.add(
                            new StockAlertRow(
                                    resultSet.getString("sku"),
                                    resultSet.getString("item_name"),
                                    resultSet.getInt("stock_quantity"),
                                    resultSet.getInt("low_stock_threshold"),
                                    resultSet.getString("stock_status")
                            )
                    );
                }
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
            stockAlertRows.clear();
            stockTableMessage.setText("Could not load stock alerts");
        }
    }

    private void loadSectionSalesChart() {
        String selectedPeriod = salesPeriodChoice.getValue();
        DateRange range = getSalesRange(selectedPeriod);
        Map<LocalDate, BigDecimal> databaseValues = loadDailySectionRevenue(range);

        updateSalesChartTitle(selectedPeriod);

        if (databaseValues == null) {
            sectionSalesChart.getData().clear();
            sectionSalesChart.setVisible(false);
            sectionSalesChart.setManaged(false);
            setMessage(noSalesMessage, "Could not load sales data", true);
            return;
        }

        LinkedHashMap<String, BigDecimal> chartValues =
                createChartValues(selectedPeriod, range, databaseValues);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<String, BigDecimal> entry : chartValues.entrySet()) {
            BigDecimal value = moneyValue(entry.getValue());
            total = total.add(value);

            XYChart.Data<String, Number> data =
                    new XYChart.Data<>(entry.getKey(), value);

            installBarTooltip(data, entry.getKey(), value);
            series.getData().add(data);
        }

        sectionSalesChart.getData().setAll(series);

        boolean hasData = total.compareTo(BigDecimal.ZERO) > 0;
        sectionSalesChart.setVisible(hasData);
        sectionSalesChart.setManaged(hasData);
        setMessage(noSalesMessage, "No sales yet!", !hasData);
    }

    private Map<LocalDate, BigDecimal> loadDailySectionRevenue(DateRange range) {
        String sql =
                "WITH sale_totals AS (" +
                        " SELECT sale_id," +
                        "        SUM(unit_price * quantity) AS subtotal" +
                        " FROM gift_shop.sale_item" +
                        " GROUP BY sale_id" +
                        ")" +
                        " SELECT s.sale_date," +
                        "        SUM(" +
                        "            CASE WHEN totals.subtotal > 0 THEN" +
                        "                (si.unit_price * si.quantity)" +
                        "                * GREATEST(" +
                        "                    totals.subtotal - (s.redeemed_points * 0.05)," +
                        "                    0" +
                        "                  ) / totals.subtotal" +
                        "            ELSE 0 END" +
                        "        ) AS revenue" +
                        " FROM gift_shop.sale s" +
                        " JOIN gift_shop.sale_item si" +
                        "      ON si.sale_id = s.sale_id" +
                        " JOIN gift_shop.\"section-item\" section_item" +
                        "      ON section_item.item_id = si.item_id" +
                        " JOIN sale_totals totals" +
                        "      ON totals.sale_id = s.sale_id" +
                        " WHERE section_item.section_id = ?" +
                        "   AND s.sale_date >= ?" +
                        "   AND s.sale_date < ?" +
                        " GROUP BY s.sale_date" +
                        " ORDER BY s.sale_date";

        Map<LocalDate, BigDecimal> values = new LinkedHashMap<>();

        try (Connection connection = DBConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, sectionId);
            statement.setDate(2, Date.valueOf(range.start()));
            statement.setDate(3, Date.valueOf(range.endExclusive()));

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    values.put(
                            resultSet.getDate("sale_date").toLocalDate(),
                            moneyValue(resultSet.getBigDecimal("revenue"))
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
        LinkedHashMap<String, BigDecimal> values = new LinkedHashMap<>();

        if (SALES_THIS_YEAR.equals(selectedPeriod)) {
            for (Month month : Month.values()) {
                values.put(
                        month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                        BigDecimal.ZERO
                );
            }

            for (Map.Entry<LocalDate, BigDecimal> entry : databaseValues.entrySet()) {
                String monthLabel = entry.getKey().getMonth().getDisplayName(
                        TextStyle.SHORT,
                        Locale.ENGLISH
                );
                values.merge(monthLabel, entry.getValue(), BigDecimal::add);
            }

            return values;
        }

        DateTimeFormatter weekFormatter = DateTimeFormatter.ofPattern(
                "EEE dd",
                Locale.ENGLISH
        );

        for (LocalDate date = range.start();
             date.isBefore(range.endExclusive());
             date = date.plusDays(1)) {

            String label = SALES_THIS_WEEK.equals(selectedPeriod)
                    ? date.format(weekFormatter)
                    : String.valueOf(date.getDayOfMonth());

            values.put(label, databaseValues.getOrDefault(date, BigDecimal.ZERO));
        }

        return values;
    }

    private void loadBestSellingItems() {
        LocalDate monthStart = LocalDate.now().withDayOfMonth(1);
        LocalDate nextMonth = monthStart.plusMonths(1);

        String sql =
                "SELECT TRIM(i.sku) AS sku," +
                        "       MAX(si.item_name) AS item_name," +
                        "       SUM(si.quantity) AS units_sold" +
                        " FROM gift_shop.sale s" +
                        " JOIN gift_shop.sale_item si" +
                        "      ON si.sale_id = s.sale_id" +
                        " JOIN gift_shop.item i" +
                        "      ON i.item_id = si.item_id" +
                        " JOIN gift_shop.\"section-item\" section_item" +
                        "      ON section_item.item_id = i.item_id" +
                        " WHERE section_item.section_id = ?" +
                        "   AND s.sale_date >= ?" +
                        "   AND s.sale_date < ?" +
                        " GROUP BY i.item_id, i.sku" +
                        " ORDER BY units_sold DESC, item_name" +
                        " LIMIT 5";

        bestSellingItemsBox.getChildren().clear();

        try (Connection connection = DBConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, sectionId);
            statement.setDate(2, Date.valueOf(monthStart));
            statement.setDate(3, Date.valueOf(nextMonth));

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    bestSellingItemsBox.getChildren().add(
                            createBestSellingRow(
                                    resultSet.getString("sku"),
                                    resultSet.getString("item_name"),
                                    resultSet.getInt("units_sold")
                            )
                    );
                }
            }

            if (bestSellingItemsBox.getChildren().isEmpty()) {
                bestSellingItemsBox.getChildren().add(
                        createListMessage("No sales yet!")
                );
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
            bestSellingItemsBox.getChildren().setAll(
                    createListMessage("Could not load best-selling items")
            );
        }
    }

    private GridPane createBestSellingRow(String sku, String itemName, int unitsSold) {
        GridPane row = new GridPane();
        row.getStyleClass().add("best-selling-row");
        row.setMaxWidth(Double.MAX_VALUE);

        for (int index = 0; index < 3; index++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(33.333);
            column.setHgrow(Priority.ALWAYS);
            row.getColumnConstraints().add(column);
        }

        row.add(createBestSellingLabel(sku), 0, 0);
        row.add(createBestSellingLabel(itemName), 1, 0);
        row.add(createBestSellingLabel(String.valueOf(unitsSold)), 2, 0);

        return row;
    }

    private Label createBestSellingLabel(String value) {
        Label label = new Label(safeText(value));
        label.getStyleClass().add("best-selling-cell");
        label.setMaxWidth(Double.MAX_VALUE);
        return label;
    }

    private Label createListMessage(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("dashboard-list-message");
        return label;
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
            salesChartTitle.setText("Section Sales for This Month");
        } else if (SALES_THIS_YEAR.equals(selectedPeriod)) {
            salesChartTitle.setText("Section Sales for This Year");
        } else {
            salesChartTitle.setText("Section Sales for This Week");
        }
    }

    private void installBarTooltip(
            XYChart.Data<String, Number> data,
            String category,
            BigDecimal value
    ) {
        data.nodeProperty().addListener((observable, oldNode, newNode) -> {
            if (newNode != null) {
                Tooltip.install(
                        newNode,
                        new Tooltip(category + "\n" + formatMoney(value))
                );
            }
        });
    }

    private void showNoSectionState() {
        sectionNameLabel.setText("No section assigned");

        activeItemsNumber.setText("--");
        revenueLabel.setText("--");
        monthlySalesLabel.setText("--");
        stockAlertsNumber.setText("--");

        manageItemsButton.setDisable(true);
        salesPeriodChoice.setDisable(true);

        stockAlertRows.clear();
        stockTableMessage.setText("No section is assigned to this manager");

        sectionSalesChart.getData().clear();
        sectionSalesChart.setVisible(false);
        sectionSalesChart.setManaged(false);
        setMessage(noSalesMessage, "No section is assigned", true);

        bestSellingItemsBox.getChildren().setAll(
                createListMessage("No section is assigned to this manager")
        );
    }

    @FXML
    private void openSectionItems(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/Items.fxml"
                    )
            );
            Parent sectionItemsView = loader.load();

            Scene scene = manageItemsButton.getScene();
            if (scene == null) {
                return;
            }

            Pane contentPane = (Pane) scene.lookup("#contentPane");
            if (contentPane == null) {
                return;
            }

            if (sectionItemsView instanceof Region region) {
                region.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                region.prefWidthProperty().bind(contentPane.widthProperty());
                region.prefHeightProperty().bind(contentPane.heightProperty());
            }

            contentPane.getChildren().setAll(sectionItemsView);

            ToggleButton itemsButton = (ToggleButton) scene.lookup("#ItemsBtn");
            if (itemsButton != null) {
                itemsButton.setSelected(true);
            }

        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    private void setMessage(Label label, String text, boolean show) {
        label.setText(text);
        label.setVisible(show);
        label.setManaged(show);
    }

    private BigDecimal moneyValue(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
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

    private String safeText(String value) {
        return value == null ? "" : value.trim();
    }

    private record DateRange(LocalDate start, LocalDate endExclusive) {
    }

    public static final class StockAlertRow {

        private final String sku;
        private final String itemName;
        private final int stock;
        private final int threshold;
        private final String status;

        public StockAlertRow(
                String sku,
                String itemName,
                int stock,
                int threshold,
                String status
        ) {
            this.sku = sku == null ? "" : sku.trim();
            this.itemName = itemName == null ? "" : itemName.trim();
            this.stock = stock;
            this.threshold = threshold;
            this.status = status == null ? "" : status.trim();
        }

        public String getSku() {
            return sku;
        }

        public String getItemName() {
            return itemName;
        }

        public int getStock() {
            return stock;
        }

        public int getThreshold() {
            return threshold;
        }

        public String getStatus() {
            return status;
        }
    }
}
