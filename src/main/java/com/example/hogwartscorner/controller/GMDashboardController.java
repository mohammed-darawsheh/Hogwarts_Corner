package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.UserSession;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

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

public class GMDashboardController {

    private static final String SECTION_THIS_MONTH = "This Month";
    private static final String SECTION_THIS_YEAR = "This Year";
    private static final String SECTION_ALL_TIME = "All Time";

    private static final String SALES_THIS_WEEK = "This Week";
    private static final String SALES_THIS_MONTH = "This Month";
    private static final String SALES_THIS_YEAR = "This Year";

    private static final LocalDate ALL_TIME_START = LocalDate.of(1900, 1, 1);
    private static final int MAX_VISIBLE_SECTIONS = 5;

    @FXML
    private VBox bestSellingItemsBox;

    @FXML
    private ChoiceBox<String> choiceSales;

    @FXML
    private ChoiceBox<String> choiceSections;

    @FXML
    private Label customerNumber;

    @FXML
    private Label dateLabel;

    @FXML
    private Label labelSales;

    @FXML
    private Label noSalesPeriod;

    @FXML
    private Label noSalesSections;

    @FXML
    private Label revenu;

    @FXML
    private Label sales;

    @FXML
    private BarChart<String, Number> salesByPeriod;

    @FXML
    private PieChart salesBySection;

    @FXML
    private Label staffNumber;

    @FXML
    private Label welcomeUser;

    @FXML
    public void initialize() {
        setupHeader();
        setupCharts();
        setupFilters();

        loadSummaryCards();
        loadSectionSales();
        loadPeriodSales();
        loadBestSellingItems();
    }

    private void setupHeader() {
        UserSession user = UserSession.getCurrentUser();
        String firstName = user == null ? "" : user.getFirstName();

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

    private void setupCharts() {
        salesBySection.setAnimated(false);
        salesBySection.setLabelsVisible(false);
        salesBySection.getStyleClass().add("dashboard-pie-chart");

        salesByPeriod.setAnimated(false);
        salesByPeriod.setLegendVisible(false);
        salesByPeriod.setCategoryGap(12);
        salesByPeriod.setBarGap(2);
        salesByPeriod.getStyleClass().add("dashboard-bar-chart");

        choiceSections.getStyleClass().add("dashboard-choice");
        choiceSales.getStyleClass().add("dashboard-choice");

        setMessage(noSalesSections, "No sales yet!", false);
        setMessage(noSalesPeriod, "No sales yet!", false);
    }

    private void setupFilters() {
        choiceSections.getItems().setAll(
                SECTION_THIS_MONTH,
                SECTION_THIS_YEAR,
                SECTION_ALL_TIME
        );
        choiceSections.setValue(SECTION_THIS_MONTH);

        choiceSales.getItems().setAll(
                SALES_THIS_WEEK,
                SALES_THIS_MONTH,
                SALES_THIS_YEAR
        );
        choiceSales.setValue(SALES_THIS_WEEK);

        choiceSections.valueProperty().addListener(
                (observable, oldValue, newValue) -> loadSectionSales()
        );

        choiceSales.valueProperty().addListener(
                (observable, oldValue, newValue) -> loadPeriodSales()
        );
    }

    private void loadSummaryCards() {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate nextMonth = monthStart.plusMonths(1);

        String sql =
                "WITH sale_totals AS (" +
                        " SELECT sale_id, SUM(unit_price * quantity) AS subtotal" +
                        " FROM gift_shop.sale_item" +
                        " GROUP BY sale_id" +
                        ") " +
                        "SELECT " +
                        " (SELECT COUNT(*) FROM gift_shop.staff_member" +
                        "  WHERE staff_state = 'ACTIVE'" +
                        "  AND staff_role IN ('cashier', 'section_manager'))" +
                        "  AS active_staff," +
                        " (SELECT COUNT(*) FROM gift_shop.customer) AS customers," +
                        " COALESCE(SUM(GREATEST(" +
                        "  COALESCE(st.subtotal, 0) - (s.redeemed_points * 0.05), 0" +
                        " )), 0) AS monthly_revenue," +
                        " COUNT(s.sale_id) AS monthly_sales" +
                        " FROM gift_shop.sale s" +
                        " LEFT JOIN sale_totals st ON st.sale_id = s.sale_id" +
                        " WHERE s.sale_date >= ? AND s.sale_date < ?";

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(monthStart));
            ps.setDate(2, Date.valueOf(nextMonth));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    staffNumber.setText(String.valueOf(rs.getInt("active_staff")));
                    customerNumber.setText(String.valueOf(rs.getInt("customers")));
                    revenu.setText(formatMoney(rs.getBigDecimal("monthly_revenue")));
                    sales.setText(String.valueOf(rs.getInt("monthly_sales")));
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            staffNumber.setText("--");
            customerNumber.setText("--");
            revenu.setText("--");
            sales.setText("--");
        }
    }

    private void loadSectionSales() {
        DateRange range = getSectionRange(choiceSections.getValue());

        String sql =
                "WITH sale_totals AS (" +
                        " SELECT sale_id, SUM(unit_price * quantity) AS subtotal" +
                        " FROM gift_shop.sale_item" +
                        " GROUP BY sale_id" +
                        "), line_values AS (" +
                        " SELECT COALESCE(sec.name, 'Unassigned') AS section_name," +
                        "        (si.unit_price * si.quantity) AS line_gross," +
                        "        st.subtotal," +
                        "        GREATEST(st.subtotal - (s.redeemed_points * 0.05), 0)" +
                        "        AS sale_net" +
                        " FROM gift_shop.sale s" +
                        " JOIN gift_shop.sale_item si ON si.sale_id = s.sale_id" +
                        " JOIN sale_totals st ON st.sale_id = s.sale_id" +
                        " LEFT JOIN gift_shop.\"section-item\" sec_item" +
                        "        ON sec_item.item_id = si.item_id" +
                        " LEFT JOIN gift_shop.\"section\" sec" +
                        "        ON sec.section_id = sec_item.section_id" +
                        " WHERE s.sale_date >= ? AND s.sale_date < ?" +
                        ") " +
                        "SELECT section_name," +
                        "       SUM(CASE WHEN subtotal > 0" +
                        "           THEN line_gross * sale_net / subtotal" +
                        "           ELSE 0 END) AS revenue" +
                        " FROM line_values" +
                        " GROUP BY section_name" +
                        " ORDER BY revenue DESC, section_name";

        salesBySection.getData().clear();

        LinkedHashMap<String, BigDecimal> sectionSales =
                new LinkedHashMap<>();

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            setRange(ps, range);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String sectionName = rs.getString("section_name");
                    BigDecimal revenue =
                            moneyValue(rs.getBigDecimal("revenue"));

                    if (revenue.compareTo(BigDecimal.ZERO) > 0) {
                        sectionSales.put(sectionName, revenue);
                    }
                }
            }

            int sectionIndex = 0;
            BigDecimal othersTotal = BigDecimal.ZERO;

            for (Map.Entry<String, BigDecimal> entry
                    : sectionSales.entrySet()) {

                if (sectionIndex < MAX_VISIBLE_SECTIONS) {
                    addSectionPieData(
                            entry.getKey(),
                            entry.getValue()
                    );
                } else {
                    othersTotal = othersTotal.add(entry.getValue());
                }

                sectionIndex++;
            }

            if (othersTotal.compareTo(BigDecimal.ZERO) > 0) {
                addSectionPieData(
                        "Others",
                        moneyValue(othersTotal)
                );
            }

            boolean hasData = !salesBySection.getData().isEmpty();

            salesBySection.setVisible(hasData);
            salesBySection.setManaged(hasData);

            setMessage(
                    noSalesSections,
                    "No sales yet!",
                    !hasData
            );

        } catch (SQLException e) {
            e.printStackTrace();

            salesBySection.getData().clear();
            salesBySection.setVisible(false);
            salesBySection.setManaged(false);

            setMessage(
                    noSalesSections,
                    "Could not load sales data",
                    true
            );
        }
    }

    private void addSectionPieData(
            String sectionName,
            BigDecimal revenue
    ) {
        PieChart.Data data = new PieChart.Data(
                sectionName,
                revenue.doubleValue()
        );

        installPieTooltip(data, revenue);
        salesBySection.getData().add(data);
    }

    private void loadPeriodSales() {
        String selectedPeriod = choiceSales.getValue();
        DateRange range = getPeriodRange(selectedPeriod);
        Map<LocalDate, BigDecimal> databaseValues = loadDailyRevenue(range);

        if (databaseValues == null) {
            salesByPeriod.getData().clear();
            salesByPeriod.setVisible(false);
            salesByPeriod.setManaged(false);
            setMessage(noSalesPeriod, "Could not load sales data", true);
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

        salesByPeriod.getData().setAll(series);
        boolean hasData = total.compareTo(BigDecimal.ZERO) > 0;

        salesByPeriod.setVisible(hasData);
        salesByPeriod.setManaged(hasData);
        setMessage(noSalesPeriod, "No sales yet!", !hasData);
        updatePeriodTitle(selectedPeriod);
    }

    private Map<LocalDate, BigDecimal> loadDailyRevenue(DateRange range) {
        String sql =
                "WITH sale_totals AS (" +
                        " SELECT sale_id, SUM(unit_price * quantity) AS subtotal" +
                        " FROM gift_shop.sale_item" +
                        " GROUP BY sale_id" +
                        ") " +
                        "SELECT s.sale_date," +
                        "       SUM(GREATEST(" +
                        "           COALESCE(st.subtotal, 0) -" +
                        "           (s.redeemed_points * 0.05), 0" +
                        "       )) AS revenue" +
                        " FROM gift_shop.sale s" +
                        " LEFT JOIN sale_totals st ON st.sale_id = s.sale_id" +
                        " WHERE s.sale_date >= ? AND s.sale_date < ?" +
                        " GROUP BY s.sale_date" +
                        " ORDER BY s.sale_date";

        Map<LocalDate, BigDecimal> values = new LinkedHashMap<>();

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            setRange(ps, range);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    values.put(
                            rs.getDate("sale_date").toLocalDate(),
                            moneyValue(rs.getBigDecimal("revenue"))
                    );
                }
            }

            return values;

        } catch (SQLException e) {
            e.printStackTrace();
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
                String label = month.getDisplayName(
                        TextStyle.SHORT,
                        Locale.ENGLISH
                );
                values.put(label, BigDecimal.ZERO);
            }

            for (Map.Entry<LocalDate, BigDecimal> entry : databaseValues.entrySet()) {
                String label = entry.getKey().getMonth().getDisplayName(
                        TextStyle.SHORT,
                        Locale.ENGLISH
                );
                values.merge(label, entry.getValue(), BigDecimal::add);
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
                        " JOIN gift_shop.sale_item si ON si.sale_id = s.sale_id" +
                        " JOIN gift_shop.item i ON i.item_id = si.item_id" +
                        " WHERE s.sale_date >= ? AND s.sale_date < ?" +
                        " GROUP BY i.item_id, i.sku" +
                        " ORDER BY units_sold DESC, item_name" +
                        " LIMIT 5";

        bestSellingItemsBox.getChildren().clear();

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(monthStart));
            ps.setDate(2, Date.valueOf(nextMonth));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    bestSellingItemsBox.getChildren().add(
                            createItemRow(
                                    rs.getString("sku"),
                                    rs.getString("item_name"),
                                    rs.getInt("units_sold")
                            )
                    );
                }
            }

            if (bestSellingItemsBox.getChildren().isEmpty()) {
                bestSellingItemsBox.getChildren().add(
                        createListMessage("No sales yet!")
                );
            }

        } catch (SQLException e) {
            e.printStackTrace();
            bestSellingItemsBox.getChildren().setAll(
                    createListMessage("Could not load best-selling items")
            );
        }
    }

    private GridPane createItemRow(String sku, String itemName, int units) {
        GridPane row = new GridPane();
        row.getStyleClass().add("best-selling-row");
        row.setMaxWidth(Double.MAX_VALUE);

        for (int i = 0; i < 3; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(33.333);
            column.setHgrow(Priority.ALWAYS);
            row.getColumnConstraints().add(column);
        }

        Label skuLabel = createItemLabel(sku);
        Label nameLabel = createItemLabel(itemName);
        Label unitsLabel = createItemLabel(String.valueOf(units));

        row.add(skuLabel, 0, 0);
        row.add(nameLabel, 1, 0);
        row.add(unitsLabel, 2, 0);

        return row;
    }

    private Label createItemLabel(String text) {
        Label label = new Label(text == null ? "" : text);
        label.getStyleClass().add("best-selling-cell");
        label.setMaxWidth(Double.MAX_VALUE);
        return label;
    }

    private Label createListMessage(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("dashboard-list-message");
        return label;
    }

    private DateRange getSectionRange(String selected) {
        LocalDate today = LocalDate.now();

        if (SECTION_THIS_YEAR.equals(selected)) {
            LocalDate start = today.withDayOfYear(1);
            return new DateRange(start, start.plusYears(1));
        }

        if (SECTION_ALL_TIME.equals(selected)) {
            return new DateRange(ALL_TIME_START, today.plusDays(1));
        }

        LocalDate start = today.withDayOfMonth(1);
        return new DateRange(start, start.plusMonths(1));
    }

    private DateRange getPeriodRange(String selected) {
        LocalDate today = LocalDate.now();

        if (SALES_THIS_MONTH.equals(selected)) {
            LocalDate start = today.withDayOfMonth(1);
            return new DateRange(start, start.plusMonths(1));
        }

        if (SALES_THIS_YEAR.equals(selected)) {
            LocalDate start = today.withDayOfYear(1);
            return new DateRange(start, start.plusYears(1));
        }

        LocalDate start = today.with(
                TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY)
        );
        return new DateRange(start, start.plusDays(7));
    }

    private void updatePeriodTitle(String selectedPeriod) {
        if (SALES_THIS_MONTH.equals(selectedPeriod)) {
            labelSales.setText("Sales for This Month");
        } else if (SALES_THIS_YEAR.equals(selectedPeriod)) {
            labelSales.setText("Sales for This Year");
        } else {
            labelSales.setText("Sales for This Week");
        }
    }

    private void setRange(PreparedStatement ps, DateRange range)
            throws SQLException {
        ps.setDate(1, Date.valueOf(range.start()));
        ps.setDate(2, Date.valueOf(range.endExclusive()));
    }

    private void setMessage(Label label, String text, boolean show) {
        label.setText(text);
        label.setVisible(show);
        label.setManaged(show);
    }

    private void installPieTooltip(PieChart.Data data, BigDecimal value) {
        Tooltip tooltip = new Tooltip(
                data.getName() + "\n" + formatMoney(value)
        );

        tooltip.setShowDelay(Duration.ZERO);
        tooltip.setHideDelay(Duration.ZERO);
        tooltip.setShowDuration(Duration.INDEFINITE);

        tooltip.setStyle(
                "-fx-background-color: #F7EFE0;" +
                        "-fx-text-fill: #422717;" +
                        "-fx-font-family: 'Century Gothic';" +
                        "-fx-font-size: 12px;" +
                        "-fx-background-radius: 8px;" +
                        "-fx-padding: 7px 10px;"
        );

        data.nodeProperty().addListener(
                (observable, oldNode, newNode) -> {
                    if (oldNode != null) {
                        Tooltip.uninstall(oldNode, tooltip);
                    }

                    if (newNode != null) {
                        Tooltip.install(newNode, tooltip);
                    }
                }
        );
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

    private record DateRange(LocalDate start, LocalDate endExclusive) {
    }
}