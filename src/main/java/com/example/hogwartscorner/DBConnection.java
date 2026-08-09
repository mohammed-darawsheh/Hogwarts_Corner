package com.example.hogwartscorner;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    private static DBConnection instance;
    private Connection connection;

    private DBConnection() throws SQLException {
        String url = requireEnvironmentVariable("DB_URL");
        String user = requireEnvironmentVariable("DB_USER");
        String password = requireEnvironmentVariable("DB_PASSWORD");

        connection = DriverManager.getConnection(url, user, password);
    }

    public static DBConnection getInstance() throws SQLException {
        if (instance == null || instance.getConnection().isClosed()) {
            instance = new DBConnection();
        }
        return instance;
    }

    public Connection getConnection() {
        return connection;
    }

    private static String requireEnvironmentVariable(String name) throws SQLException {
        String value = System.getenv(name);

        if (value == null || value.isBlank()) {
            throw new SQLException(
                    "Missing required environment variable: " + name
            );
        }

        return value;
    }
}
