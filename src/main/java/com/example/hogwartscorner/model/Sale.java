package com.example.hogwartscorner.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public class Sale {
    private int saleId;
    private LocalDate saleDate;
    private LocalTime saleTime;
    private String cashierName;
    private String customerName;
    private String paymentMethod;
    private BigDecimal discount;
    private BigDecimal total;

    public Sale(
            int saleId,
            LocalDate saleDate,
            LocalTime saleTime,
            String cashierName,
            String customerName,
            String paymentMethod,
            BigDecimal discount,
            BigDecimal total
    ) {
        this.saleId = saleId;
        this.saleDate = saleDate;
        this.saleTime = saleTime;
        this.cashierName = cashierName;
        this.customerName = customerName;
        this.paymentMethod = paymentMethod;
        this.discount = discount;
        this.total = total;
    }

    public int getSaleId() {
        return saleId;
    }

    public LocalDate getSaleDate() {
        return saleDate;
    }

    public LocalTime getSaleTime() {
        return saleTime;
    }

    public String getCashierName() {
        return cashierName;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public BigDecimal getDiscount() {
        return discount;
    }

    public BigDecimal getTotal() {
        return total;
    }
}
