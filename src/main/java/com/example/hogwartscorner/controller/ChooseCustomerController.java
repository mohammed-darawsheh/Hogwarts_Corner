package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.model.Customer;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;
import java.util.function.Consumer;

public class ChooseCustomerController {

    @FXML
    private Button cancelBtn;

    @FXML
    private Button chooseBtn;

    @FXML
    private TableView<Customer> customerTable;

    @FXML
    private TableColumn<Customer, String> nameCol;

    @FXML
    private TableColumn<Customer, String> phoneCol;

    @FXML
    private TableColumn<Customer, Integer> pointsCol;

    @FXML
    private Button registerBtn;

    @FXML
    private TextField searchBar;

    private final ObservableList<Customer> customers =
            FXCollections.observableArrayList();

    private final FilteredList<Customer> filteredCustomers =
            new FilteredList<>(customers, customer -> true);

    private Consumer<Customer> onCustomerChosen;

    @FXML
    public void initialize() {
        nameCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getName()
                )
        );

        phoneCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getFormattedPhoneNumber()
                )
        );

        pointsCol.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getLoyaltyPoints()
                )
        );

        customerTable.setItems(filteredCustomers);
        customerTable.setPlaceholder(
                createPlaceholder("No customers found")
        );
        chooseBtn.setDisable(true);

        customerTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) ->
                        chooseBtn.setDisable(newValue == null)
                );

        customerTable.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY
                    && event.getClickCount() == 2
                    && customerTable.getSelectionModel()
                    .getSelectedItem() != null) {
                chooseSelectedCustomer();
            }
        });

        searchBar.textProperty().addListener(
                (observable, oldValue, newValue) -> filterCustomers()
        );

        chooseBtn.setOnAction(event -> chooseSelectedCustomer());
        registerBtn.setOnAction(event -> openRegisterForm());
        cancelBtn.setOnAction(event -> closeWindow());

        loadCustomers();
    }

    public void setOnCustomerChosen(
            Consumer<Customer> callback
    ) {
        this.onCustomerChosen = callback;
    }

    private void loadCustomers() {
        customers.clear();

        String sql =
                "SELECT c.customer_id, c.first_name, c.last_name, " +
                        "c.phone_number, c.loyalty_points_balance, " +
                        "COUNT(cs.sale_id) AS past_sales " +
                        "FROM gift_shop.customer c " +
                        "LEFT JOIN gift_shop.\"customer-sale\" cs " +
                        "ON cs.customer_id = c.customer_id " +
                        "GROUP BY c.customer_id, c.first_name, " +
                        "c.last_name, c.phone_number, " +
                        "c.loyalty_points_balance " +
                        "ORDER BY c.first_name, c.last_name";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    customers.add(new Customer(
                            result.getInt("customer_id"),
                            result.getString("first_name") + " "
                                    + result.getString("last_name"),
                            result.getString("phone_number"),
                            result.getInt("loyalty_points_balance"),
                            result.getInt("past_sales")
                    ));
                }
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
            customerTable.setPlaceholder(
                    createPlaceholder("Could not load customers")
            );
        }

        filterCustomers();
    }

    private void filterCustomers() {
        String searchText = searchBar.getText();

        String search = searchText == null
                ? ""
                : searchText.trim().toLowerCase(Locale.ROOT);

        String phoneSearch = searchText == null
                ? ""
                : searchText.replaceAll("\\D", "");

        filteredCustomers.setPredicate(customer ->
                search.isEmpty()
                        || customer.getName()
                        .toLowerCase(Locale.ROOT)
                        .contains(search)
                        || (!phoneSearch.isEmpty()
                        && customer.getPhoneNumber()
                        .replaceAll("\\D", "")
                        .contains(phoneSearch))
        );
    }

    private void chooseSelectedCustomer() {
        Customer customer = customerTable
                .getSelectionModel()
                .getSelectedItem();

        if (customer == null) {
            return;
        }

        if (onCustomerChosen != null) {
            onCustomerChosen.accept(customer);
        }

        closeWindow();
    }

    private void openRegisterForm() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/example/hogwartscorner/views/EditCustomerForm.fxml"
                    )
            );

            Parent root = loader.load();
            EditCustomerFormController controller = loader.getController();
            controller.setCreateMode();
            controller.setOnCustomerSaved(customer -> {
                if (onCustomerChosen != null) {
                    onCustomerChosen.accept(customer);
                }
                closeWindow();
            });

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);

            if (customerTable.getScene() != null) {
                stage.initOwner(customerTable.getScene().getWindow());
            }

            stage.setTitle("Register Customer");
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.sizeToScene();
            stage.showAndWait();

        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    private void closeWindow() {
        Stage stage = (Stage) cancelBtn.getScene().getWindow();
        stage.close();
    }

    private Label createPlaceholder(String text) {
        Label label = new Label(text);
        label.setTextFill(Color.web("#422717"));
        return label;
    }
}
