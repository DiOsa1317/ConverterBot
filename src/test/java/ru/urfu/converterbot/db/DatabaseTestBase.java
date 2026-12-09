package ru.urfu.converterbot.db;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import ru.urfu.converterbot.BotApplicationContext;
import ru.urfu.converterbot.BotLogic;
import ru.urfu.converterbot.domain.repository.*;

import java.sql.SQLException;
import java.util.Properties;
import java.util.UUID;

public abstract class DatabaseTestBase {

    protected DatabaseConfig db;
    protected BotApplicationContext context;
    protected BotLogic botLogic;

    protected ConversionUnitRepository unitRepository;
    protected ConversionRateRepository rateRepository;
    protected ConversionHistoryRepository historyRepository;
    protected CustomConversionRepository customRepository;

    @BeforeEach
    void initDatabase() throws SQLException {
        var props = new Properties();
        props.setProperty("db.url", "jdbc:h2:mem:test_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        props.setProperty("db.user", "sa");
        db = new DatabaseConfig("config/database.properties", props);

        context = new BotApplicationContext(db);
        botLogic = new BotLogic(context.textProcessor, context.actionProcessor);

        unitRepository = context.unitRepository;
        rateRepository = context.rateRepository;
        historyRepository = context.historyRepository;
        customRepository = context.customConversionRepository;
    }

    @AfterEach
    void closeDatabase() {
        context.close();
    }
}
