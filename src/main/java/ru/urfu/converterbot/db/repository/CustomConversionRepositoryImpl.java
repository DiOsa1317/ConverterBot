package ru.urfu.converterbot.db.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.urfu.converterbot.db.DatabaseConnection;
import ru.urfu.converterbot.db.SqlExecutor;
import ru.urfu.converterbot.domain.models.CustomConversion;
import ru.urfu.converterbot.domain.repository.CustomConversionRepository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomConversionRepositoryImpl implements CustomConversionRepository {

    private static final Logger logger =
            LoggerFactory.getLogger(CustomConversionRepositoryImpl.class);

    private final DatabaseConnection dbConnection;

    public CustomConversionRepositoryImpl(DatabaseConnection dbConnection) {
        this.dbConnection = dbConnection;
    }

    @Override
    public boolean save(CustomConversion conversion) {
        String sql = """
                INSERT INTO custom_conversions
                    (chat_id, from_unit_id, to_unit_id, rate, created_at)
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
                """;

        try {
            return SqlExecutor.execute(dbConnection, sql, (connection, statement) -> {
                statement.setLong(1, conversion.chatId());
                statement.setLong(2, conversion.fromUnitId());
                statement.setLong(3, conversion.toUnitId());
                statement.setBigDecimal(4, conversion.rate());

                return statement.executeUpdate() > 0;
            });
        } catch (SQLException exception) {
            logger.error("Не удалось сохранить кастомный перевод: {}", conversion, exception);
            return false;
        }
    }

    @Override
    public Optional<CustomConversion> findByChatIdFromAndAndTo(
            long chatId,
            long from,
            long to
    ) {
        String sql = """
                SELECT from_unit_id, to_unit_id, rate
                FROM custom_conversions
                WHERE chat_id = ? AND from_unit_id = ? AND to_unit_id = ?
                """;

        try {
            return SqlExecutor.execute(dbConnection, sql, (connection, statement) -> {
                bindIds(statement, chatId, from, to);

                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next()
                            ? Optional.of(mapConversion(resultSet, chatId))
                            : Optional.empty();
                }
            });
        } catch (SQLException exception) {
            logger.error(
                    "Не удалось найти кастомный перевод: chatId={}, from={}, to={}",
                    chatId, from, to, exception
            );
            return Optional.empty();
        }
    }

    @Override
    public List<CustomConversion> findAllOutgoing(long chatId) {
        String sql = """
                SELECT from_unit_id, to_unit_id, rate
                FROM custom_conversions
                WHERE chat_id = ?
                ORDER BY from_unit_id, to_unit_id
                """;

        try {
            return SqlExecutor.execute(dbConnection, sql, (connection, statement) -> {
                statement.setLong(1, chatId);

                List<CustomConversion> conversions = new ArrayList<>();

                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        conversions.add(mapConversion(resultSet, chatId));
                    }
                }

                return conversions;
            });
        } catch (SQLException exception) {
            logger.error("Не удалось получить кастомные переводы для chatId={}",
                    chatId, exception);
            return new ArrayList<>();
        }
    }

    @Override
    public boolean deleteByChatIdAndFromAndTo(long chatId, long from, long to) {
        String sql = """
                DELETE FROM custom_conversions
                WHERE chat_id = ? AND from_unit_id = ? AND to_unit_id = ?
                """;

        try {
            return SqlExecutor.execute(dbConnection, sql, (connection, statement) -> {
                bindIds(statement, chatId, from, to);
                return statement.executeUpdate() > 0;
            });
        } catch (SQLException exception) {
            logger.error(
                    "Не удалось удалить кастомный перевод: chatId={}, from={}, to={}",
                    chatId, from, to, exception
            );
            return false;
        }
    }

    @Override
    public boolean updateCustomConversion(
            long chatId,
            long from,
            long to,
            BigDecimal rate
    ) {
        String sql = """
                UPDATE custom_conversions
                SET rate = ?, created_at = CURRENT_TIMESTAMP
                WHERE chat_id = ? AND from_unit_id = ? AND to_unit_id = ?
                """;

        try {
            return SqlExecutor.execute(dbConnection, sql, (connection, statement) -> {
                statement.setBigDecimal(1, rate);
                statement.setLong(2, chatId);
                statement.setLong(3, from);
                statement.setLong(4, to);

                return statement.executeUpdate() > 0;
            });
        } catch (SQLException exception) {
            logger.error(
                    "Не удалось обновить кастомный перевод: chatId={}, from={}, to={}",
                    chatId, from, to, exception
            );
            return false;
        }
    }

    @Override
    public List<String> findAllUnitNames(long chatId) {
        String sql = """
                SELECT DISTINCT unit.name
                FROM conversion_units unit
                JOIN custom_conversions conversion
                  ON unit.id = conversion.from_unit_id
                  OR unit.id = conversion.to_unit_id
                WHERE conversion.chat_id = ?
                ORDER BY unit.name
                """;

        try {
            return SqlExecutor.execute(dbConnection, sql, (connection, statement) -> {
                statement.setLong(1, chatId);

                List<String> names = new ArrayList<>();

                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        names.add(resultSet.getString("name"));
                    }
                }

                return names;
            });
        } catch (SQLException exception) {
            logger.error("Не удалось получить названия единиц для chatId={}",
                    chatId, exception);
            return new ArrayList<>();
        }
    }

    private void bindIds(
            java.sql.PreparedStatement statement,
            long chatId,
            long from,
            long to
    ) throws SQLException {
        statement.setLong(1, chatId);
        statement.setLong(2, from);
        statement.setLong(3, to);
    }

    private CustomConversion mapConversion(ResultSet resultSet, long chatId)
            throws SQLException {
        return new CustomConversion(
                resultSet.getLong("from_unit_id"),
                resultSet.getLong("to_unit_id"),
                resultSet.getBigDecimal("rate"),
                chatId
        );
    }
}
