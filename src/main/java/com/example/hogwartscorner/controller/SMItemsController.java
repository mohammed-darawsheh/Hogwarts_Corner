package com.example.hogwartscorner.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class SMItemsController {

    @FXML
    private TableColumn<?, ?> CostCol;

    @FXML
    private TableColumn<?, ?> ItemNameCol;

    @FXML
    private TableView<?> ItemTable;

    @FXML
    private TableColumn<?, ?> PriceCol;

    @FXML
    private TableColumn<?, ?> SKUCol;

    @FXML
    private TableColumn<?, ?> StateCol;

    @FXML
    private TableColumn<?, ?> StockCol;

    @FXML
    private TableColumn<?, ?> SupplierCol;

    @FXML
    private TableColumn<?, ?> actionCol;

    @FXML
    private Button addItemBtn;

    @FXML
    private Button clearBtn;

    @FXML
    private Label dateLabel;

    @FXML
    private ChoiceBox<?> filterBySuppliers;

    @FXML
    private TextField searchBar;

    @FXML
    void clearFilters(ActionEvent event) {

    }

    @FXML
    void openAddItemForm(ActionEvent event) {

    }

}
