package com.example.hogwartscorner;

public class UserSession {

    private static UserSession currentUser;

    private final int staffId;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final String username;
    private final String role;

    private UserSession(
            int staffId,
            String firstName,
            String lastName,
            String email,
            String username,
            String role
    ) {
        this.staffId = staffId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.username = username;
        this.role = role;
    }

    public static void createSession(
            int staffId,
            String firstName,
            String lastName,
            String email,
            String username,
            String role
    ) {
        currentUser = new UserSession(
                staffId,
                firstName,
                lastName,
                email,
                username,
                role
        );
    }

    public static UserSession getCurrentUser() {
        return currentUser;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static void clearSession() {
        currentUser = null;
    }

    public int getStaffId() {
        return staffId;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public String getEmail() {
        return email;
    }

    public String getUsername() {
        return username;
    }

    public String getRole() {
        return role;
    }
}
