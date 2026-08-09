package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.DBConnection;
import com.example.hogwartscorner.model.Customer;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class CustomersController {

    @FXML
    private TableColumn<Customer, String> NameCol;

    @FXML
    private TableColumn<Customer, Integer> PastSalesCol;

    @FXML
    private TableColumn<Customer, String> PhoneCol;

    @FXML
    private TableColumn<Customer, Integer> PointsCol;

    @FXML
    private TableView<Customer> customerTable;

    @FXML
    private Label dateLabel;

    @FXML
    private TextField searchBar;

    private final ObservableList<Customer> customers =
            FXCollections.observableArrayList();

    private FilteredList<Customer> filteredCustomers;

    @FXML
    public void initialize() {
        dateLabel.setText(
                LocalDate.now().format(
                        DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")
                )
        );

        PhoneCol.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        cellData.getValue().getFormattedPhoneNumber()
                )
        );
        NameCol.setCellValueFactory(
                new PropertyValueFactory<>("name")
        );
        PointsCol.setCellValueFactory(
                new PropertyValueFactory<>("loyaltyPoints")
        );
        PastSalesCol.setCellValueFactory(
                new PropertyValueFactory<>("pastSales")
        );
        filteredCustomers = new FilteredList<>(customers, customer -> true);
        customerTable.setItems(filteredCustomers);

        searchBar.textProperty().addListener(
                (observable, oldValue, newValue) -> filterCustomers(newValue)
        );

        loadCustomers();
    }

    private void loadCustomers() {
        customers.clear();

        String sql =
                "SELECT c.customer_id, c.first_name, c.last_name, " +
                        "c.phone_number, c.loyalty_points_balance, " +
                        "COUNT(cs.sale_id) AS past_sales " +
                        "FROM gift_shop.customer c " +
                        "LEFT JOIN gift_shop.\"customer-sale\" cs " +
                        "ON c.customer_id = cs.customer_id " +
                        "GROUP BY c.customer_id, c.first_name, c.last_name, " +
                        "c.phone_number, c.loyalty_points_balance " +
                        "ORDER BY c.customer_id";

        try {
            Connection connection =
                    DBConnection.getInstance().getConnection();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    String fullName =
                            result.getString("first_name") + " " +
                                    result.getString("last_name");

                    customers.add(new Customer(
                            result.getInt("customer_id"),
                            fullName,
                            result.getString("phone_number"),
                            result.getInt("loyalty_points_balance"),
                            result.getInt("past_sales")
                    ));
                }
            }

        } catch (SQLException exception) {
            exception.printStackTrace();
        }
    }

    private void filterCustomers(String searchText) {
        String search = searchText == null
                ? ""
                : searchText.trim().toLowerCase(Locale.ROOT);

        String phoneSearch = searchText == null
                ? ""
                : searchText.replaceAll("\\D", "");

        filteredCustomers.setPredicate(customer -> {
            if (search.isEmpty()) {
                return true;
            }

            return customer.getName()
                    .toLowerCase(Locale.ROOT)
                    .contains(search)
                    || (!phoneSearch.isEmpty()
                    && customer.getPhoneNumber()
                    .replaceAll("\\D", "")
                    .contains(phoneSearch));
        });
    }
}
