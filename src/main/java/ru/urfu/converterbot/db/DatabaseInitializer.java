package ru.urfu.converterbot.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

/**
 * Инициализатор базы данных.
 */
public class DatabaseInitializer {

    private final SqlExecutor sqlExecutor;

    public DatabaseInitializer(SqlExecutor sqlExecutor) {
        this.sqlExecutor = sqlExecutor;
    }

    /**
     * Создает таблицы на основе SQL-схемы.
     */
    public void initSchema() throws SQLException {
        String schema = loadSchema();


        for (String sql : schema.split(";")) {
            if (!sql.isBlank()) {
                sqlExecutor.execute(sql, (connection, statement) -> {
                    statement.execute();
                    return null;
                });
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