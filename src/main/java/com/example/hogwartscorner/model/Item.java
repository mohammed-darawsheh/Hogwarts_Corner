package com.example.hogwartscorner.model;

import java.math.BigDecimal;

public class Item {
    private int itemId;
    private String sku;
    private String name;
    private String sectionCode;
    private String supplierCode;
    private BigDecimal costPrice;
    private BigDecimal sellingPrice;
    private int stockQuantity;
    private int lowStockThreshold;
    private String itemState;

    public Item(int itemId, String sku, String name, String sectionCode, String supplierCode,
                BigDecimal costPrice, BigDecimal sellingPrice, int stockQuantity,
                int lowStockThreshold, String itemState) {
        this.itemId = itemId;
        this.sku = sku;
        this.name = name;
        this.sectionCode = sectionCode;
        this.supplierCode = supplierCode;
        this.costPrice = costPrice;
        this.sellingPrice = sellingPrice;
        this.stockQuantity = stockQuantity;
        this.lowStockThreshold = lowStockThreshold;
        this.itemState = itemState;
    }

    public int getItemId() {
        return itemId;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public String getSectionCode() {
        return sectionCode;
    }

    public String getSupplierCode() {
        return supplierCode;
    }

    public BigDecimal getCostPrice() {
        return costPrice;
    }

    public BigDecimal getSellingPrice() {
        return sellingPrice;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public int getLowStockThreshold() {
        return lowStockThreshold;
    }

    public String getItemState() {
        return itemState;
    }
}