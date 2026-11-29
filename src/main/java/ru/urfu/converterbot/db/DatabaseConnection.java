package ru.urfu.converterbot.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 *  Подключение к встроенной БД H2.
 * */
public class DatabaseConnection {

    private static final String JDBC_URL = "jdbc:h2:./converterbot";
    private static final String JDBC_USER = "converter";
    private static final String JDBC_PASSWORD = "";

    /** Подключается к базе данных */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                JDBC_URL,
                JDBC_USER,
                JDBC_PASSWORD
        );
    }
}