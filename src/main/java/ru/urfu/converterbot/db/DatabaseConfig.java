package ru.urfu.converterbot.db;

/**
 *  Подключение к встроенной БД H2.
 * */
public class DatabaseConfig {

    public final String jdbcUrl;
    public final String jdbcUser;
    public final String jdbcPassword;

    public DatabaseConfig(String jdbcUrl, String jdbcUser, String jdbcPassword) {
        this.jdbcUrl = jdbcUrl;
        this.jdbcUser = jdbcUser;
        this.jdbcPassword = jdbcPassword;
    }
}
