package com.example.hogwartscorner.model;

public class MovementItem {

    private final int itemId;
    private final String sku;
    private final String name;
    private final int stockQuantity;
    private final boolean hasSupplier;

    public MovementItem(
            int itemId,
            String sku,
            String name,
            int stockQuantity,
            boolean hasSupplier
    ) {
        this.itemId = itemId;
        this.sku = sku == null ? "" : sku.trim();
        this.name = name;
        this.stockQuantity = stockQuantity;
        this.hasSupplier = hasSupplier;
    }

    public int getItemId() {
        return itemId;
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

    public String getName() {
        return name;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public boolean hasSupplier() {
        return hasSupplier;
    }
}
