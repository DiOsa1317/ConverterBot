package ru.urfu.converterbot.db.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.urfu.converterbot.db.DatabaseConnection;
import ru.urfu.converterbot.db.SqlExecutor;
import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.repository.ConversionUnitRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Класс, отвечающий за доступ к таблице conversion_units */
public class ConversionUnitRepositoryImpl implements ConversionUnitRepository {

    private static final Logger logger =
            LoggerFactory.getLogger(ConversionUnitRepositoryImpl.class);

    private final DatabaseConnection dbConnection;

    public ConversionUnitRepositoryImpl(DatabaseConnection dbConnection) {
        this.dbConnection = dbConnection;
    }

    /**
     * Ищет единицу измерения по коду.
     *
     * @param code код единицы измерения
     * @return найденная единица или пустой Optional
     */
    @Override
    public Optional<ConversionUnit> findByCode(String code) {
        String sql = """
                SELECT id, code, name, category
                FROM conversion_units
                WHERE code = ?
                """;

        try {
            return SqlExecutor.execute(dbConnection, sql, statement -> {
                statement.setString(1, code);

                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return Optional.empty();
                    }

                    return Optional.of(mapUnit(resultSet));
                }
            });
        } catch (SQLException exception) {
            logger.error("Не удалось найти единицу измерения: code={}", code, exception);
            return Optional.empty();
        }
    }

    /**
     * Возвращает все единицы измерения, отсортированные по категории и коду.
     *
     * @return список единиц измерения
     */
    @Override
    public List<ConversionUnit> findAll() {
        String sql = """
                SELECT id, code, name, category
                FROM conversion_units
                ORDER BY category, code
                """;

        try {
            return SqlExecutor.execute(dbConnection, sql, statement -> {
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

    /**
     * Сохраняет новую единицу измерения.
     *
     * @param unit единица измерения
     * @return true, если сохранение прошло успешно
     */
    @Override
    public boolean save(ConversionUnit unit) {
        String sql = """
                INSERT INTO conversion_units (code, name, category)
                VALUES (?, ?, ?)
                """;

        try {
            return SqlExecutor.execute(dbConnection, sql, statement -> {
                statement.setString(1, unit.code());
                statement.setString(2, unit.name());
                statement.setString(3, unit.category());

                return statement.executeUpdate() > 0;
            });
        } catch (SQLException exception) {
            logger.error("Не удалось сохранить единицу измерения: {}", unit, exception);
            return false;
        }
    }

    private ConversionUnit mapUnit(ResultSet resultSet) throws SQLException {
        return new ConversionUnit(
                resultSet.getLong("id"),
                resultSet.getString("code"),
                resultSet.getString("name"),
                resultSet.getString("category")
        );
    }
}
