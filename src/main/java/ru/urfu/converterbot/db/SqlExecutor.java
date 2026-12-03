package ru.urfu.converterbot.db;

import org.h2.jdbcx.JdbcConnectionPool;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Утилита для выполнения SQL-запросов.
 */
public final class SqlExecutor implements AutoCloseable {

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

    private final JdbcConnectionPool pool;

    public SqlExecutor(DatabaseConfig dbConfig) {
        this.pool = JdbcConnectionPool.create(
                dbConfig.jdbcUrl, dbConfig.jdbcUser, dbConfig.jdbcPassword);
    }

    /**
     * Выполняет SQL-запрос и возвращает соединение в пул.
     *
     * @param sql SQL-запрос
     * @param action действие над подключением и запросом
     * @param <T> тип результата
     * @return результат выполнения действия
     * @throws SQLException при ошибке SQL
     */
    public <T> T execute(String sql, SqlFunction<T> action) throws SQLException {
        try (Connection connection = pool.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            return action.apply(connection, statement);
        }
    }

    @Override
    public void close() {
        pool.dispose();
    }
}