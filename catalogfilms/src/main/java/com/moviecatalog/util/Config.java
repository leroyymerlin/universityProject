package com.moviecatalog.util;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class Config {
    private final Properties properties;

    public Config() {
        properties = new Properties();
        loadProperties();
    }

    private void loadProperties() {
        try {
            // Попробовать загрузить из файла
            //для частных настроек при переиспользовании сервиса
            try (FileInputStream fis = new FileInputStream("config.properties")) {
                properties.load(fis);
            }
        } catch (IOException e) {
            // Использовать значения по умолчанию
            setDefaultProperties();
        }

        // Переопределить значения переменными окружения
        overrideWithEnvironmentVariables();
    }

    //если сервис переиспользуется, то необходимо настраивать config.properties
    private void setDefaultProperties() {
        properties.setProperty("server.port", "8443");
        properties.setProperty("server.host", "0.0.0.0");
        properties.setProperty("db.url", "jdbc:postgresql://localhost:5432/moviecatalog");
        properties.setProperty("db.user", "postgres");
        properties.setProperty("db.password", "postgres");
        properties.setProperty("ssl.keystore.path", "keystore.p12");
        properties.setProperty("ssl.keystore.password", "password");
        properties.setProperty("session.timeout.hours", "24");
        properties.setProperty("cors.allowed.origins", "*");
    }

    private void overrideWithEnvironmentVariables() {
        overrideProperty("server.port", "PORT");
        overrideProperty("db.url", "DB_URL");
        overrideProperty("db.user", "DB_USER");
        overrideProperty("db.password", "DB_PASSWORD");
        overrideProperty("ssl.keystore.password", "SSL_KEYSTORE_PASSWORD");
    }

    private void overrideProperty(String propertyName, String envVarName) {
        String envValue = System.getenv(envVarName);
        if (envValue != null && !envValue.isEmpty()) {
            properties.setProperty(propertyName, envValue);
        }
    }

    public String getProperty(String key) {
        return properties.getProperty(key);
    }

    public String getProperty(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    public int getIntProperty(String key, int defaultValue) {
        try {
            return Integer.parseInt(properties.getProperty(key));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public boolean getBooleanProperty(String key, boolean defaultValue) {
        String value = properties.getProperty(key);
        if (value == null) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value);
    }
}
