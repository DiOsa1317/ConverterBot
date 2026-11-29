package ru.urfu.converterbot.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

/**
 * Инициализатор базы данных.
 */
public class DatabaseInitializer {

    private final DatabaseConnection databaseConnection;

    public DatabaseInitializer(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    /**
     * Создает таблицы на основе SQL-схемы.
     */
    public void initSchema() throws SQLException {
        String schema = loadSchema();

        try (var connection = databaseConnection.getConnection();
             var statement = connection.createStatement()) {

            for (String sql : schema.split(";")) {
                if (!sql.isBlank()) {
                    statement.execute(sql);
                }
            }
        }
    }

    private String loadSchema() throws SQLException {
        try (InputStream input = getClass()
                .getClassLoader()
                .getResourceAsStream("db/schema.sql")) {

            if (input == null) {
                throw new SQLException("Файл db/schema.sql не найден");
            }

            return new String(input.readAllBytes(), StandardCharsets.UTF_8);

        } catch (IOException e) {
            throw new SQLException("Не удалось прочитать SQL-схему", e);
        }
    }
}