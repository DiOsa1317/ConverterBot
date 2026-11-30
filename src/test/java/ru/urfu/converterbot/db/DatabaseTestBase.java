package ru.urfu.converterbot.db;

import org.junit.jupiter.api.BeforeEach;
import ru.urfu.converterbot.db.repository.*;
import ru.urfu.converterbot.domain.repository.*;

import java.sql.SQLException;

public abstract class DatabaseTestBase {
    protected DatabaseConnection db;
    protected ConversionUnitRepository unitRepository;
    protected ConversionRateRepository rateRepository;
    protected ConversionHistoryRepository historyRepository;
    protected CustomConversionRepository customRepository;

    @BeforeEach
    void initDatabase() throws SQLException {
        db = new TestDatabaseConnection();
        new DatabaseInitializer(db).initSchema();

        unitRepository = new ConversionUnitRepositoryImpl(db);
        rateRepository = new ConversionRateRepositoryImpl(db);
        historyRepository = new ConversionHistoryRepositoryImpl(db);
        customRepository = new CustomConversionRepositoryImpl(db);

        new StandardConversionDataInitializer(unitRepository, rateRepository).initialize();
    }
}
