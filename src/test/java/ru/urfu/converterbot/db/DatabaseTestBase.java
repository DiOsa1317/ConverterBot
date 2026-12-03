package ru.urfu.converterbot.db;

import org.junit.jupiter.api.BeforeEach;
import ru.urfu.converterbot.BotApplication;
import ru.urfu.converterbot.BotApplicationContext;
import ru.urfu.converterbot.BotLogic;
import ru.urfu.converterbot.db.repository.*;
import ru.urfu.converterbot.domain.repository.*;

import java.sql.SQLException;
import java.util.UUID;

public abstract class DatabaseTestBase {

    protected DatabaseConnection db;
    protected BotApplicationContext context;
    protected BotLogic botLogic;

    protected ConversionUnitRepository unitRepository;
    protected ConversionRateRepository rateRepository;
    protected ConversionHistoryRepository historyRepository;
    protected CustomConversionRepository customRepository;

    @BeforeEach
    void initDatabase() throws SQLException {
        String url = "jdbc:h2:mem:test_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        db = new TestDatabaseConnection(url, "sa", "");
        new DatabaseInitializer(db).initSchema();

        context = new BotApplicationContext(db);
        botLogic = BotApplication.createBotLogic(context.textProcessor, context.actionProcessor);

        unitRepository = context.unitRepository;
        rateRepository = context.rateRepository;
        historyRepository = context.historyRepository;
        customRepository = context.customConversionRepository;
    }
}
