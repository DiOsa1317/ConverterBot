package ru.urfu.converterbot.db;

import java.util.UUID;

public class TestDatabaseConnection extends DatabaseConnection {

    public TestDatabaseConnection() {
        super("jdbc:h2:mem:test_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
    }

    public TestDatabaseConnection(String jdbcUrl, String user, String password) {
        super(jdbcUrl, user, password);
    }
}