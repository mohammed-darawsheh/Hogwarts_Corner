package com.example.hogwartscorner.model;

public class ManagerItem {
    private final int managerId;
    private final String fullName;

    public ManagerItem(int managerId, String fullName) {
        this.managerId = managerId;
        this.fullName = fullName;
    }

    public int getManagerId() {
        return managerId;
    }

    public String getFullName() {
        return fullName;
    }

    @Override
    public String toString() {
        return fullName;
    }
}