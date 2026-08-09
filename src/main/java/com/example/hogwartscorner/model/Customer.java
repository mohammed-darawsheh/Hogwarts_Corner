package com.example.hogwartscorner.model;

public class Customer {

    private final int customerId;
    private final String name;
    private final String phoneNumber;
    private final int loyaltyPoints;
    private final int pastSales;

    public Customer(int customerId, String name, String phoneNumber,
                    int loyaltyPoints, int pastSales) {
        this.customerId = customerId;
        this.name = name;
        this.phoneNumber = phoneNumber;
        this.loyaltyPoints = loyaltyPoints;
        this.pastSales = pastSales;
    }

    public int getCustomerId() {
        return customerId;
    }

    public String getName() {
        return name;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getFormattedPhoneNumber() {
        if (phoneNumber == null) {
            return "";
        }

        String digits = phoneNumber.replaceAll("\\D", "");

        if (digits.length() != 10) {
            return phoneNumber;
        }

        return digits.substring(0, 3) + "-"
                + digits.substring(3, 6) + "-"
                + digits.substring(6);
    }

    public int getLoyaltyPoints() {
        return loyaltyPoints;
    }

    public int getPastSales() {
        return pastSales;
    }
}
