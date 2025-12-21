package com.moviecatalog.repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseManager {
    private static DatabaseManager instance;
    private Connection connection;
    private final Properties properties;

    private DatabaseManager() {
        properties = new Properties();
        loadProperties();
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    private void loadProperties() {
        properties.setProperty("db.url", System.getenv().getOrDefault("DB_URL",
                "jdbc:postgresql://localhost:5432/moviecatalog"));
        properties.setProperty("db.user", System.getenv().getOrDefault("DB_USER", "postgres"));
        properties.setProperty("db.password", System.getenv().getOrDefault("DB_PASSWORD", "postgres"));
        properties.setProperty("db.driver", "org.postgresql.Driver");
    }

    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            try {
                Class.forName(properties.getProperty("db.driver"));
                connection = DriverManager.getConnection(
                        properties.getProperty("db.url"),
                        properties.getProperty("db.user"),
                        properties.getProperty("db.password")
                );
                // Настройка соединения
                connection.setAutoCommit(false);
            } catch (ClassNotFoundException e) {
                throw new SQLException("Database driver not found", e);
            }
        }
        return connection;
    }

    public void commit() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.commit();
        }
    }

}
