package ru.urfu.converterbot.db.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.urfu.converterbot.db.DatabaseConnection;
import ru.urfu.converterbot.db.SqlExecutor;
import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.repository.ConversionUnitRepository;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ConversionUnitRepositoryImpl implements ConversionUnitRepository {

    private static final Logger logger =
            LoggerFactory.getLogger(ConversionUnitRepositoryImpl.class);

    private final DatabaseConnection dbConnection;

    public ConversionUnitRepositoryImpl(DatabaseConnection dbConnection) {
        this.dbConnection = dbConnection;
    }

    @Override
    public Optional<ConversionUnit> findByCode(String code) {
        return findOne("""
                SELECT id, chat_id, code, name, category, aliases
                FROM conversion_units
                WHERE code = ? AND chat_id IS NULL
                """, code);
    }

    public Optional<ConversionUnit> findByCodeAndChatId(String code, long chatId) {
        String sql = """
                SELECT id, chat_id, code, name, category, aliases
                FROM conversion_units
                WHERE code = ? AND chat_id = ?
                """;

        try {
            return SqlExecutor.execute(dbConnection, sql, (connection, statement) -> {
                statement.setString(1, code);
                statement.setLong(2, chatId);

                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next()
                            ? Optional.of(mapUnit(resultSet))
                            : Optional.empty();
                }
            });
        } catch (SQLException exception) {
            logger.error("Не удалось найти пользовательскую единицу: code={}, chatId={}",
                    code, chatId, exception);
            return Optional.empty();
        }
    }

    private Optional<ConversionUnit> findOne(String sql, String code) {
        try {
            return SqlExecutor.execute(dbConnection, sql, (connection, statement) -> {
                statement.setString(1, code);

                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next()
                            ? Optional.of(mapUnit(resultSet))
                            : Optional.empty();
                }
            });
        } catch (SQLException exception) {
            logger.error("Не удалось найти единицу измерения: code={}", code, exception);
            return Optional.empty();
        }
    }

    @Override
    public List<String> findAliasesByCode(String code) {
        return findByCode(code)
                .map(ConversionUnit::aliases)
                .orElseGet(List::of);
    }

    @Override
    public List<ConversionUnit> findAll() {
        return findUnits("""
                SELECT id, chat_id, code, name, category, aliases
                FROM conversion_units
                ORDER BY category, code
                """, null);
    }

    public List<ConversionUnit> findAllStandard() {
        return findUnits("""
                SELECT id, chat_id, code, name, category, aliases
                FROM conversion_units
                WHERE chat_id IS NULL
                ORDER BY category, code
                """, null);
    }

    public List<ConversionUnit> findAllByChatId(long chatId) {
        return findUnits("""
                SELECT id, chat_id, code, name, category, aliases
                FROM conversion_units
                WHERE chat_id = ?
                ORDER BY category, code
                """, chatId);
    }

    /** Стандартные единицы плюс пользовательские единицы указанного чата. */
    public List<ConversionUnit> findAllAvailableToChat(long chatId) {
        return findUnits("""
                SELECT id, chat_id, code, name, category, aliases
                FROM conversion_units
                WHERE chat_id IS NULL OR chat_id = ?
                ORDER BY category, code
                """, chatId);
    }

    @Override
    public boolean isEmpty() {
        var sql = "SELECT COUNT(*) FROM conversion_units";
        try {
            return SqlExecutor.execute(dbConnection, sql, (conn, statement) -> {
                try (var resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return true;
                    }
                    return resultSet.getInt(1) == 0;
                }
            });
        } catch (SQLException exception) {
            logger.error("Не удалось проверить пустоту таблицы единиц измерения", exception);
            return true;
        }
    }

    private List<ConversionUnit> findUnits(String sql, Long chatId) {
        try {
            return SqlExecutor.execute(dbConnection, sql, (connection, statement) -> {
                if (chatId != null) {
                    statement.setLong(1, chatId);
                }

                List<ConversionUnit> units = new ArrayList<>();

                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        units.add(mapUnit(resultSet));
                    }
                }

                return units;
            });
        } catch (SQLException exception) {
            logger.error("Не удалось получить список единиц измерения", exception);
            return new ArrayList<>();
        }
    }

    @Override
    public boolean save(ConversionUnit unit) {
        String sql = """
                INSERT INTO conversion_units (chat_id, code, name, category, aliases)
                VALUES (?, ?, ?, ?, ?)
                """;

        try {
            return SqlExecutor.execute(dbConnection, sql, (connection, statement) -> {
                if (unit.chatId() == null) {
                    statement.setNull(1, java.sql.Types.BIGINT);
                } else {
                    statement.setLong(1, unit.chatId());
                }

                statement.setString(2, unit.code());
                statement.setString(3, unit.name());
                statement.setString(4, unit.category());

                Array aliases = connection.createArrayOf(
                        "VARCHAR",
                        unit.aliases().toArray()
                );

                try {
                    statement.setArray(5, aliases);
                    return statement.executeUpdate() > 0;
                } finally {
                    aliases.free();
                }
            });
        } catch (SQLException exception) {
            logger.error("Не удалось сохранить единицу измерения: {}", unit, exception);
            return false;
        }
    }

    private ConversionUnit mapUnit(ResultSet resultSet) throws SQLException {
        return new ConversionUnit(
                resultSet.getLong("id"),
                resultSet.getObject("chat_id", Long.class),
                resultSet.getString("code"),
                resultSet.getString("name"),
                resultSet.getString("category"),
                mapAliases(resultSet)
        );
    }

    private List<String> mapAliases(ResultSet resultSet) throws SQLException {
        Array sqlArray = resultSet.getArray("aliases");

        if (sqlArray == null) {
            return List.of();
        }

        try {
            Object[] values = (Object[]) sqlArray.getArray();
            List<String> aliases = new ArrayList<>(values.length);

            for (Object value : values) {
                if (value != null) {
                    aliases.add(value.toString());
                }
            }

            return List.copyOf(aliases);
        } finally {
            sqlArray.free();
        }
    }
}
