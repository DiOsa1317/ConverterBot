package ru.urfu.converterbot.db;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 *  Подключение к встроенной БД H2.
 * */
public class DatabaseConnection {

    private final String jdbcUrl;
    private final String jdbcUser;
    private final String jdbcPassword;

    public DatabaseConnection() {
        this("config.properties");
    }

    public DatabaseConnection(String configFileName) {
        var properties = new Properties();
        try (InputStream input = new FileInputStream(configFileName)) {
            properties.load(input);
        } catch (IOException e) {
            throw new RuntimeException("Не удалось загрузить конфигурацию: " + configFileName, e);
        }
        this.jdbcUrl = properties.getProperty("db.url", "jdbc:h2:./converterbot");
        this.jdbcUser = properties.getProperty("db.user", "converter");
        this.jdbcPassword = properties.getProperty("db.password", "");
    }

    public DatabaseConnection(String jdbcUrl, String jdbcUser, String jdbcPassword) {
        this.jdbcUrl = jdbcUrl;
        this.jdbcUser = jdbcUser;
        this.jdbcPassword = jdbcPassword;
    }

    /** Подключается к базе данных */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, jdbcUser, jdbcPassword);
    }
}