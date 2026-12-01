package ru.urfu.converterbot.db.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.urfu.converterbot.db.DatabaseConnection;
import ru.urfu.converterbot.db.SqlExecutor;
import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.domain.repository.ConversionRateRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/* Класс, отвечающий за доступ к таблице conversion_rates */
public class ConversionRateRepositoryImpl implements ConversionRateRepository {

    private static final Logger logger =
            LoggerFactory.getLogger(ConversionRateRepositoryImpl.class);

    private final DatabaseConnection dbConnection;

    public ConversionRateRepositoryImpl(DatabaseConnection dbConnection) {
        this.dbConnection = dbConnection;
    }

    @Override
    public Optional<ConversionRate> findByCodes(String fromCode, String toCode) {
        String sql = """
                SELECT source.code AS from_code,
                       target.code AS to_code,
                       rates.multiplier,
                       rates.offset_value
                FROM conversion_rates rates
                JOIN conversion_units source ON rates.from_unit_id = source.id
                JOIN conversion_units target ON rates.to_unit_id = target.id
                WHERE source.code = ? AND target.code = ?
                """;

        try {
            return SqlExecutor.execute(dbConnection, sql, (connection, statement) -> {
                statement.setString(1, fromCode);
                statement.setString(2, toCode);

                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return Optional.empty();
                    }

                    return Optional.of(mapRate(resultSet));
                }
            });
        } catch (SQLException exception) {
            logger.error(
                    "Не удалось найти коэффициент конвертации: {} -> {}",
                    fromCode, toCode, exception
            );
            return Optional.empty();
        }
    }

    @Override
    public List<ConversionRate> findAll() {
        String sql = """
                SELECT source.code AS from_code,
                       target.code AS to_code,
                       rates.multiplier,
                       rates.offset_value
                FROM conversion_rates rates
                JOIN conversion_units source ON rates.from_unit_id = source.id
                JOIN conversion_units target ON rates.to_unit_id = target.id
                ORDER BY source.code, target.code
                """;

        try {
            return SqlExecutor.execute(dbConnection, sql, (connection, statement) -> {
                List<ConversionRate> rates = new ArrayList<>();

                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        rates.add(mapRate(resultSet));
                    }
                }

                return rates;
            });
        } catch (SQLException exception) {
            logger.error("Не удалось получить коэффициенты конвертации", exception);
            return new ArrayList<>();
        }
    }

    @Override
    public boolean saveOrUpdate(ConversionRate rate) {
        return saveAll(List.of(rate));
    }

    @Override
    public boolean saveAll(List<ConversionRate> rates) {
        String sql = """
                MERGE INTO conversion_rates
                    (from_unit_id, to_unit_id, multiplier, offset_value)
                KEY (from_unit_id, to_unit_id)
                VALUES (
                    (SELECT id FROM conversion_units WHERE code = ?),
                    (SELECT id FROM conversion_units WHERE code = ?),
                    ?,
                    ?
                )
                """;

        try {
            return SqlExecutor.execute(dbConnection, sql, (connection, statement) -> {
                connection.setAutoCommit(false);

                try {
                    for (ConversionRate rate : rates) {
                        statement.setString(1, rate.fromCode());
                        statement.setString(2, rate.toCode());
                        statement.setBigDecimal(3, rate.multiplier());
                        statement.setBigDecimal(4, rate.offsetValue());

                        statement.executeUpdate();
                    }

                    connection.commit();
                    return true;

                } catch (SQLException exception) {
                    connection.rollback();
                    throw exception;
                }
            });

        } catch (SQLException exception) {
            logger.error("Не удалось сохранить коэффициенты конвертации", exception);
            return false;
        }
    }

    private ConversionRate mapRate(ResultSet resultSet) throws SQLException {
        return new ConversionRate(
                resultSet.getString("from_code"),
                resultSet.getString("to_code"),
                resultSet.getBigDecimal("multiplier"),
                resultSet.getBigDecimal("offset_value")
        );
    }
}
