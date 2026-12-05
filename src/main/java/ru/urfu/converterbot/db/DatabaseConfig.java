package ru.urfu.converterbot.db;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 *  Подключение к встроенной БД H2.
 * */
public class DatabaseConfig {

    public final String jdbcUrl;
    public final String jdbcUser;
    public final String jdbcPassword;

    public DatabaseConfig() {
        this("config.properties");
    }

    public DatabaseConfig(String configFileName) {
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

    public DatabaseConfig(String jdbcUrl, String jdbcUser, String jdbcPassword) {
        this.jdbcUrl = jdbcUrl;
        this.jdbcUser = jdbcUser;
        this.jdbcPassword = jdbcPassword;
    }
}