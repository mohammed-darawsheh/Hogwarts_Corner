package com.example.hogwartscorner.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class InventoryTransaction {

    private final int transactionId;
    private final String sku;
    private final String itemName;
    private final LocalDate date;
    private final LocalTime time;
    private final String type;
    private final int quantity;
    private final String staffName;
    private final String note;
    private final String sectionCode;

    public InventoryTransaction(
            int transactionId,
            String sku,
            String itemName,
            LocalDate date,
            LocalTime time,
            String type,
            int quantity,
            String staffName,
            String note,
            String sectionCode
    ) {
        this.transactionId = transactionId;
        this.sku = sku == null ? "" : sku.trim();
        this.itemName = itemName;
        this.date = date;
        this.time = time;
        this.type = type;
        this.quantity = quantity;
        this.staffName = staffName;
        this.note = note == null ? "" : note;
        this.sectionCode = sectionCode == null ? "" : sectionCode.trim();
    }

    public int getTransactionId() {
        return transactionId;
    }

    public String getSku() {
        return sku;
    }

    public String getFormattedSku() {
        if (sku.matches("HGC\\d{6}")) {
            return sku.substring(0, 3)
                    + "-" + sku.substring(3, 5)
                    + "-" + sku.substring(5);
        }
        return sku;
    }

    public String getItemName() {
        return itemName;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getTime() {
        return time;
    }

    public String getType() {
        return type;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getStaffName() {
        return staffName;
    }

    public String getNote() {
        return note;
    }

    public String getSectionCode() {
        return sectionCode;
    }
}
