package com.example.hogwartscorner.controller;
import com.example.hogwartscorner.model.StaffMember;
import com.example.hogwartscorner.DBConnection;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class StaffController {

    @FXML
    private TableColumn<StaffMember, Void> ActionCol;

    @FXML
    private TableColumn<StaffMember, String> DetailsCol;

    @FXML
    private TableColumn<StaffMember, String> EmailCol;

    @FXML
    private TableColumn<StaffMember, LocalDate> HireDateCol;

    @FXML
    private TableColumn<StaffMember, String> NameCol;

    @FXML
    private TableColumn<StaffMember, String> PhoneCol;

    @FXML
    private TableColumn<StaffMember, String> RoleCol;

    @FXML
    private TableColumn<StaffMember, BigDecimal> SalaryCol;

    @FXML
    private TableView<StaffMember> StaffTable;

    @FXML
    private TableColumn<StaffMember, String> StateCol;

    @FXML
    private TableColumn<StaffMember, String> UsernameCol;

    @FXML
    private Button clearBtn;

    @FXML
    private Label dateLabel;

    @FXML
    private ChoiceBox<String> filterByRole;

    @FXML
    private ChoiceBox<String> filterByState;

    @FXML
    private Button newStaffBtn;

    @FXML
    private TextField searchBar;

    private final ObservableList<StaffMember> allStaff =
            FXCollections.observableArrayList();

    private final FilteredList<StaffMember> filteredStaff =
            new FilteredList<>(allStaff, staff -> true);

    @FXML
    public void initialize() {
        dateLabel.setText(
                LocalDate.now().format(
                        DateTimeFormatter.ofPattern(
                                "EEEE, dd MMMM yyyy"
                        )
                )
        );

        setupTableColumns();
        setupFilters();

        StaffTable.setItems(filteredStaff);

        searchBar.textProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );

        filterByRole.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );

        filterByState.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );

        loadStaff();
    }

    private void setupTableColumns() {
        UsernameCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getUsername()
                )
        );

        NameCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getFullName()
                )
        );

        EmailCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getEmail()
                )
        );

        PhoneCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        formatPhoneNumber(
                                cellData.getValue().getPhoneNumber()
                        )
                )
        );

        RoleCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        formatRole(
                                cellData.getValue().getRole()
                        )
                )
        );

        SalaryCol.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getSalary()
                )
        );

        DetailsCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getDetails()
                )
        );

        HireDateCol.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getHireDate()
                )
        );

        StateCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getState()
                )
        );

        setupDetailsColumn();
        setupStateColumn();
        setupActionColumn();

        // Give the action buttons enough space
        SalaryCol.setPrefWidth(80);
        ActionCol.setPrefWidth(170);
        ActionCol.setMinWidth(170);
    }

    private void setupDetailsColumn() {
        DetailsCol.setCellFactory(column ->
                new TableCell<StaffMember, String>() {

                    private final Label detailsLabel = new Label();

                    {
                        detailsLabel.setWrapText(true);
                        detailsLabel.setAlignment(Pos.CENTER_LEFT);
                        detailsLabel.setMaxWidth(Double.MAX_VALUE);

                        detailsLabel.prefWidthProperty().bind(
                                DetailsCol.widthProperty().subtract(10)
                        );
                    }

                    @Override
                    protected void updateItem(
                            String details,
                            boolean empty
                    ) {
                        super.updateItem(details, empty);

                        if (empty || details == null) {
                            setText(null);
                            setGraphic(null);
                            return;
                        }

                        detailsLabel.setText(details);

                        setText(null);
                        setGraphic(detailsLabel);
                        setAlignment(Pos.CENTER_LEFT);
                    }
                }
        );
    }

    private void setupStateColumn() {
        StateCol.setCellFactory(column ->
                new TableCell<StaffMember, String>() {

                    private final Circle stateCircle =
                            new Circle(6);

                    private final Tooltip stateTooltip =
                            new Tooltip();

                    {
                        Tooltip.install(
                                stateCircle,
                                stateTooltip
                        );
                    }

                    @Override
                    protected void updateItem(
                            String state,
                            boolean empty
                    ) {
                        super.updateItem(state, empty);

                        if (empty || state == null) {
                            setText(null);
                            setGraphic(null);
                            return;
                        }

                        if ("ACTIVE".equalsIgnoreCase(state)) {
                            stateCircle.setFill(
                                    Color.web("#388E3C")
                            );

                            stateTooltip.setText("Active");
                        } else {
                            stateCircle.setFill(
                                    Color.web("#D32F2F")
                            );

                            stateTooltip.setText("Inactive");
                        }

                        setText(null);
                        setGraphic(stateCircle);
                        setAlignment(Pos.CENTER);
                    }
                }
        );
    }

    private void setupActionColumn() {
        ActionCol.setText("Action");
        ActionCol.setSortable(false);

        ActionCol.setCellFactory(column ->
                new TableCell<StaffMember, Void>() {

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
                                        "-fx-font-size: 10px;" +
                                        "-fx-padding: 5 10;"
                        );

                        stateButton.setMinWidth(75);

                        buttonsBox.setAlignment(Pos.CENTER);

                        editButton.setOnAction(event -> {
                            StaffMember staff =
                                    getStaffForCurrentRow();

                            if (staff != null) {
                                openEditStaffForm(staff);
                            }
                        });

                        stateButton.setOnAction(event -> {
                            StaffMember staff =
                                    getStaffForCurrentRow();

                            if (staff != null) {
                                changeStaffState(staff);
                            }
                        });
                    }

                    private StaffMember getStaffForCurrentRow() {
                        if (getIndex() < 0
                                || getIndex()
                                >= getTableView()
                                .getItems()
                                .size()) {

                            return null;
                        }

                        return getTableView()
                                .getItems()
                                .get(getIndex());
                    }

                    @Override
                    protected void updateItem(
                            Void item,
                            boolean empty
                    ) {
                        super.updateItem(item, empty);

                        if (empty
                                || getIndex() < 0
                                || getIndex()
                                >= getTableView()
                                .getItems()
                                .size()) {

                            setGraphic(null);
                            return;
                        }

                        StaffMember staff =
                                getTableView()
                                        .getItems()
                                        .get(getIndex());

                        if ("ACTIVE".equalsIgnoreCase(
                                staff.getState())) {

                            stateButton.setText("Deactivate");

                            stateButton.setStyle(
                                    "-fx-background-color: #C62828;" +
                                            "-fx-text-fill: white;" +
                                            "-fx-font-size: 10px;" +
                                            "-fx-padding: 5 7;"
                            );
                        } else {
                            stateButton.setText("Activate");

                            stateButton.setStyle(
                                    "-fx-background-color: #388E3C;" +
                                            "-fx-text-fill: white;" +
                                            "-fx-font-size: 10px;" +
                                            "-fx-padding: 5 7;"
                            );
                        }

                        setText(null);
                        setGraphic(buttonsBox);
                        setAlignment(Pos.CENTER);
                    }
                }
        );
    }

    private void setupFilters() {
        filterByRole.getItems().setAll(
                "All Roles",
                "Section Manager",
                "Cashier"
        );

        filterByRole.setValue("All Roles");

        filterByState.getItems().setAll(
                "All States",
                "Active",
                "Inactive"
        );

        filterByState.setValue("All States");
    }

    private void loadStaff() {
        allStaff.clear();

        String sql =
                "SELECT sm.staff_id, sm.username, sm.first_name, " +
                        "sm.last_name, sm.email, sm.phone_number, " +
                        "sm.staff_role::text AS staff_role, " +
                        "sm.salary, sm.hire_date, " +
                        "sm.staff_state::text AS staff_state, " +
                        "c.shift_type::text AS shift_type, " +
                        "manager.office_phone_number, " +
                        "section.code AS section_code, " +
                        "section.name AS section_name " +

                        "FROM gift_shop.staff_member sm " +

                        "LEFT JOIN gift_shop.cashier c " +
                        "ON c.staff_id = sm.staff_id " +

                        "LEFT JOIN gift_shop.section_manager manager " +
                        "ON manager.staff_id = sm.staff_id " +

                        "LEFT JOIN gift_shop.\"manager-section\" ms " +
                        "ON ms.manager_id = manager.manager_id " +

                        "LEFT JOIN gift_shop.\"section\" section " +
                        "ON section.section_id = ms.section_id " +

                        "WHERE sm.staff_role IN " +
                        "('section_manager', 'cashier') " +

                        "ORDER BY sm.staff_id ASC";

        try (Connection connection =
                     DBConnection.getInstance().getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql);

             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                String role =
                        result.getString("staff_role");

                String details = buildDetails(
                        role,
                        result.getString("shift_type"),
                        result.getString("office_phone_number"),
                        result.getString("section_code"),
                        result.getString("section_name")
                );

                LocalDate hireDate = null;

                if (result.getDate("hire_date") != null) {
                    hireDate = result
                            .getDate("hire_date")
                            .toLocalDate();
                }

                StaffMember staff = new StaffMember(
                        result.getInt("staff_id"),
                        result.getString("username"),
                        result.getString("first_name")
                                + " "
                                + result.getString("last_name"),
                        result.getString("email"),
                        result.getString("phone_number"),
                        role,
                        result.getBigDecimal("salary"),
                        details,
                        hireDate,
                        result.getString("staff_state")
                );

                allStaff.add(staff);
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
        }

        applyFilters();
    }

    private String buildDetails(
            String role,
            String shiftType,
            String officePhone,
            String sectionCode,
            String sectionName
    ) {
        if ("section_manager".equalsIgnoreCase(role)) {
            String section = "-";

            if (sectionCode != null
                    && !sectionCode.trim().isEmpty()) {

                section = sectionCode.trim();

                if (sectionName != null
                        && !sectionName.trim().isEmpty()) {

                    section += " - " + sectionName.trim();
                }
            }

            return "Manages: "
                    + section
                    + " | Office: "
                    + formatPhoneNumber(officePhone);
        }

        if ("cashier".equalsIgnoreCase(role)) {
            if (shiftType == null
                    || shiftType.trim().isEmpty()) {

                return "Shift: -";
            }

            return "Shift: " + shiftType.trim();
        }

        return "-";
    }

    private void applyFilters() {
        String searchText = searchBar.getText() == null
                ? ""
                : searchBar.getText()
                .trim()
                .toLowerCase(Locale.ROOT);

        String selectedRole =
                filterByRole.getValue();

        String selectedState =
                filterByState.getValue();

        filteredStaff.setPredicate(staff -> {
            boolean matchesSearch =
                    searchText.isEmpty()
                            || staff.getFullName()
                            .toLowerCase(Locale.ROOT)
                            .contains(searchText)
                            || staff.getUsername()
                            .toLowerCase(Locale.ROOT)
                            .contains(searchText);

            boolean matchesRole =
                    selectedRole == null
                            || "All Roles".equals(selectedRole)
                            || selectedRole.equals(
                            formatRole(staff.getRole())
                    );

            boolean matchesState =
                    selectedState == null
                            || "All States".equals(selectedState)
                            || selectedState.equalsIgnoreCase(
                            staff.getState()
                    );

            return matchesSearch
                    && matchesRole
                    && matchesState;
        });
    }

    private void changeStaffState(StaffMember staff) {
        boolean deactivating =
                "ACTIVE".equalsIgnoreCase(staff.getState());

        boolean removeSectionRelation = false;

        if (deactivating
                && "section_manager".equalsIgnoreCase(
                staff.getRole()
        )) {
            String managedSection;

            try {
                managedSection = findManagedSection(
                        staff.getStaffId()
                );
            } catch (SQLException exception) {
                exception.printStackTrace();
                return;
            }

            if (managedSection != null) {
                boolean confirmed =
                        showDeactivateManagerWarning(
                                managedSection
                        );

                if (!confirmed) {
                    return;
                }

                removeSectionRelation = true;
            }
        }

        updateStaffState(
                staff.getStaffId(),
                deactivating ? "INACTIVE" : "ACTIVE",
                removeSectionRelation
        );
    }

    private String findManagedSection(int managerId)
            throws SQLException {

        String sql =
                "SELECT TRIM(s.code) AS section_code, " +
                        "s.name AS section_name " +
                        "FROM gift_shop.\"manager-section\" ms " +
                        "JOIN gift_shop.\"section\" s " +
                        "ON s.section_id = ms.section_id " +
                        "WHERE ms.manager_id = ?";

        try (Connection connection =
                     DBConnection.getInstance().getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, managerId);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }

                return result.getString("section_code")
                        + " - "
                        + result.getString("section_name");
            }
        }
    }

    private boolean showDeactivateManagerWarning(
            String managedSection
    ) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/" +
                                    "Warning.fxml"
                    )
            );

            Parent root = loader.load();

            WarningController controller =
                    loader.getController();

            controller.setMessage(
                    "Section " + managedSection +
                            " will become without a Section Manager."
            );

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);

            if (StaffTable.getScene() != null) {
                stage.initOwner(
                        StaffTable.getScene().getWindow()
                );
            }

            stage.setTitle("Warning");
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.sizeToScene();
            stage.showAndWait();

            return controller.isConfirmed();

        } catch (IOException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    private void updateStaffState(
            int staffId,
            String newState,
            boolean removeSectionRelation
    ) {
        Connection connection = null;
        boolean oldAutoCommit = true;
        boolean updated = false;

        try {
            connection =
                    DBConnection.getInstance().getConnection();

            oldAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            if (removeSectionRelation) {
                String deleteRelationSql =
                        "DELETE FROM " +
                                "gift_shop.\"manager-section\" " +
                                "WHERE manager_id = ?";

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     deleteRelationSql
                             )) {

                    statement.setInt(1, staffId);
                    statement.executeUpdate();
                }
            }

            String updateStateSql =
                    "UPDATE gift_shop.staff_member " +
                            "SET staff_state = " +
                            "CAST(? AS gift_shop.active_state) " +
                            "WHERE staff_id = ?";

            try (PreparedStatement statement =
                         connection.prepareStatement(
                                 updateStateSql
                         )) {

                statement.setString(1, newState);
                statement.setInt(2, staffId);

                if (statement.executeUpdate() != 1) {
                    throw new SQLException(
                            "Staff member was not found."
                    );
                }
            }

            connection.commit();
            updated = true;

        } catch (SQLException exception) {
            if (connection != null) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    rollbackException.printStackTrace();
                }
            }

            exception.printStackTrace();

        } finally {
            if (connection != null) {
                try {
                    connection.setAutoCommit(oldAutoCommit);
                } catch (SQLException exception) {
                    exception.printStackTrace();
                }
            }
        }

        if (updated) {
            loadStaff();
        }
    }

    private void openEditStaffForm(StaffMember staff) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/" +
                                    "EditStaffForm.fxml"
                    )
            );

            Parent root = loader.load();

            EditStaffFormController controller =
                    loader.getController();

            controller.setStaff(staff.getStaffId());
            controller.setOnSaveCallback(this::loadStaff);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);

            if (StaffTable.getScene() != null) {
                stage.initOwner(
                        StaffTable.getScene().getWindow()
                );
            }

            stage.setTitle("Edit Staff Member");
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.sizeToScene();
            stage.showAndWait();

        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    private String formatRole(String role) {
        if ("section_manager".equalsIgnoreCase(role)) {
            return "Section Manager";
        }

        if ("cashier".equalsIgnoreCase(role)) {
            return "Cashier";
        }

        return role == null ? "-" : role;
    }

    private String formatPhoneNumber(String phoneNumber) {
        if (phoneNumber == null
                || phoneNumber.trim().isEmpty()) {

            return "-";
        }

        String digits =
                phoneNumber.replaceAll("[^0-9]", "");

        if (digits.startsWith("00970")) {
            digits = digits.substring(5);
        } else if (digits.startsWith("970")) {
            digits = digits.substring(3);
        } else if (digits.startsWith("00972")) {
            digits = digits.substring(5);
        } else if (digits.startsWith("972")) {
            digits = digits.substring(3);
        }


        if (digits.length() == 9
                && digits.startsWith("5")) {

            digits = "0" + digits;
        }


        if (digits.length() == 8
                && !digits.startsWith("0")) {

            digits = "0" + digits;
        }


        if (digits.length() == 10) {
            return digits.substring(0, 3)
                    + "-"
                    + digits.substring(3, 6)
                    + "-"
                    + digits.substring(6);
        }


        if (digits.length() == 9) {
            return digits.substring(0, 2)
                    + "-"
                    + digits.substring(2, 5)
                    + "-"
                    + digits.substring(5);
        }

        return digits;
    }

    @FXML
    void clearFilters(ActionEvent event) {
        searchBar.clear();
        filterByRole.setValue("All Roles");
        filterByState.setValue("All States");

        applyFilters();
    }

    @FXML
    void openNewStaffForm(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/StaffForm.fxml"
                    )
            );

            Parent root = loader.load();

            Stage stage = new Stage();

            stage.initModality(
                    Modality.APPLICATION_MODAL
            );

            if (StaffTable.getScene() != null) {
                stage.initOwner(
                        StaffTable.getScene().getWindow()
                );
            }

            stage.setTitle("New Staff Member");
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.sizeToScene();
            stage.showAndWait();

            loadStaff();

        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

}
