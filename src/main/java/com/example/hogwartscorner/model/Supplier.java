package com.example.hogwartscorner.model;

public class Supplier {
    private int supplierId;
    private String code;
    private String name;
    private String email;
    private String phoneNumber;
    private int itemCount;

    public Supplier(int supplierId, String code, String name, String email, String phoneNumber, int itemCount) {
        this.supplierId = supplierId;
        this.code = code;
        this.name = name;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.itemCount = itemCount;
    }

    public int getSupplierId() { return supplierId; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhoneNumber() { return phoneNumber; }
    public int getItemCount() { return itemCount; }
}