package ru.urfu.converterbot.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Утилита для выполнения SQL-запросов.
 */
public final class SqlExecutor {

    private SqlExecutor() {
    }

    /**
     * Функция выполнения SQL-запроса.
     *
     * @param <T> тип результата
     */
    @FunctionalInterface
    public interface SqlFunction<T> {

        /**
         * Выполняет действие с подключением и подготовленным запросом.
         *
         * @param connection подключение к базе данных
         * @param statement подготовленный SQL-запрос
         * @return результат выполнения
         * @throws SQLException при ошибке SQL
         */
        T apply(Connection connection, PreparedStatement statement)
                throws SQLException;
    }

    /**
     * Выполняет SQL-запрос и закрывает использованные ресурсы.
     *
     * @param dbConnection источник подключений к базе данных
     * @param sql SQL-запрос
     * @param action действие над подключением и запросом
     * @param <T> тип результата
     * @return результат выполнения действия
     * @throws SQLException при ошибке SQL
     */
    public static <T> T execute(
            DatabaseConnection dbConnection,
            String sql,
            SqlFunction<T> action
    ) throws SQLException {

        try (Connection connection = dbConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            return action.apply(connection, statement);
        }
    }
}