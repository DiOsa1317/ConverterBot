package ru.urfu.converterbot.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;

public class TestDatabaseConnection extends DatabaseConnection {

    private final String url;
    private final String user;
    private final String password;

    public TestDatabaseConnection() {
        this("jdbc:h2:mem:test_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
    }

    public TestDatabaseConnection(String jdbcUrl, String user, String password) {
        this.url = jdbcUrl;
        this.user = user;
        this.password = password;
    }

    @Override
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }
}
