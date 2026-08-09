package com.example.hogwartscorner.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class StaffMember {

    private final int staffId;
    private final String username;
    private final String fullName;
    private final String email;
    private final String phoneNumber;
    private final String role;
    private final BigDecimal salary;
    private final String details;
    private final LocalDate hireDate;
    private final String state;

    public StaffMember(
            int staffId,
            String username,
            String fullName,
            String email,
            String phoneNumber,
            String role,
            BigDecimal salary,
            String details,
            LocalDate hireDate,
            String state
    ) {
        this.staffId = staffId;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.role = role;
        this.salary = salary;
        this.details = details;
        this.hireDate = hireDate;
        this.state = state;
    }

    public int getStaffId() {
        return staffId;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getRole() {
        return role;
    }

    public BigDecimal getSalary() {
        return salary;
    }

    public String getDetails() {
        return details;
    }

    public LocalDate getHireDate() {
        return hireDate;
    }

    public String getState() {
        return state;
    }
}