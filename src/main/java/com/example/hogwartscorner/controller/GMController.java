package com.example.hogwartscorner.controller;

import com.example.hogwartscorner.UserSession;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;

public class GMController {

    @FXML
    private ToggleButton AccountBtn;

    @FXML
    private ToggleButton AnalyticsBtn;

    @FXML
    private ToggleButton CustomersBtn;

    @FXML
    private ToggleButton DashboardBtn;

    @FXML
    private ToggleButton InventoryTransactionsBtn;

    @FXML
    private ToggleButton ItemsBtn;

    @FXML
    private ToggleButton ReportsBtn;

    @FXML
    private ToggleButton SalesBtn;

    @FXML
    private ToggleButton SectionsBtn;

    @FXML
    private ToggleButton StaffBtn;

    @FXML
    private ToggleButton SuppliersBtn;

    @FXML
    private Pane contentPane;

    @FXML
    private ToggleButton logOutBtn;

    @FXML
    private BorderPane rootPane;

    @FXML
    private ToggleGroup sideBarGroup;


    public void initialize() {

        sideBarGroup.selectedToggleProperty().addListener((observable, oldToggle, newToggle) -> {
            if (newToggle == null) {
                sideBarGroup.selectToggle(oldToggle);
            }
        });
        DashboardBtn.fire();
    }

    private void loadView(String fxmlName) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/example/hogwartscorner/views/" + fxmlName)
            );
            Parent view = loader.load();
            contentPane.getChildren().setAll(view);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    void logoutAction(ActionEvent event) {
        try {
            UserSession.clearSession();

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/hogwartscorner/views/login.fxml"));
            Parent loginRoot = loader.load();

            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();


            stage.setScene(new Scene(loginRoot));
            stage.show();


        } catch (Exception e) {
            e.printStackTrace();}

    }

    @FXML
    void viewAccount(ActionEvent event) {
        loadView("Profile.fxml");
    }

    @FXML
    void viewAnalytics(ActionEvent event) {

    }

    @FXML
    void viewCustomers(ActionEvent event) {
        loadView("Customers.fxml");
    }

    @FXML
    void viewDashboard(ActionEvent event) {
        loadView("GMDashboard.fxml");
    }

    @FXML
    void viewInventoryTransactions(ActionEvent event) {
        loadView("InventoryTransactions.fxml");
    }

    @FXML
    void viewItems(ActionEvent event) {
        loadView("Items.fxml");

    }

    @FXML
    void viewReports(ActionEvent event) {
        loadView("GMReports.fxml");
    }

    @FXML
    void viewSales(ActionEvent event) {
        loadView("Sales.fxml");
    }

    @FXML
    void viewSections(ActionEvent event) {
        loadView("Sections.fxml");
    }

    @FXML
    void viewStaff(ActionEvent event) {
        loadView("Staff.fxml");
    }

    @FXML
    void viewSuppliers(ActionEvent event) {
        loadView("Suppliers.fxml");
    }

}
