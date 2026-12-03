package ru.urfu.converterbot;

import ru.urfu.converterbot.db.DatabaseConfig;
import ru.urfu.converterbot.db.DatabaseInitializer;
import ru.urfu.converterbot.db.SqlExecutor;
import ru.urfu.converterbot.db.StandardConversionDataInitializer;
import ru.urfu.converterbot.db.repository.*;
import ru.urfu.converterbot.domain.repository.*;
import ru.urfu.converterbot.keyboard.KeyboardFactory;
import ru.urfu.converterbot.keyboard.service.*;
import ru.urfu.converterbot.service.*;
import ru.urfu.converterbot.service.converters.*;

import java.sql.SQLException;

public class BotApplicationContext {

    public final SqlExecutor sqlExecutor;
    public final ConversionUnitRepository unitRepository;
    public final ConversionRateRepository rateRepository;
    public final CustomConversionRepository customConversionRepository;
    public final ConversionHistoryRepository historyRepository;

    public final CurrencyRateService currencyRateService;
    public final CurrencyConverter currencyConverter;
    public final LengthConverter lengthConverter;
    public final WeightConverter weightConverter;
    public final TemperatureConverter temperatureConverter;
    public final CustomConverter customConverter;

    public final BotService botService;
    public final ConversionDataService conversionDataService;
    public final HistoryDataService historyDataService;
    public final BotMessageFormatter botMessageFormatter;
    public final ClientInputParser clientInputParser;
    public final ConversionStateService stateService;
    public final KeyboardFactory keyboardFactory;
    public final TextProcessor textProcessor;
    public final ActionProcessor actionProcessor;

    public BotApplicationContext(DatabaseConfig dbConnection) throws SQLException {
        var sqlExecutor = new SqlExecutor(dbConnection);
        this.sqlExecutor = sqlExecutor;

        new DatabaseInitializer(sqlExecutor).initSchema();

        this.unitRepository = new ConversionUnitRepositoryImpl(sqlExecutor);
        this.rateRepository = new ConversionRateRepositoryImpl(sqlExecutor);
        this.customConversionRepository = new CustomConversionRepositoryImpl(sqlExecutor);
        this.historyRepository = new ConversionHistoryRepositoryImpl(sqlExecutor);

        if( this.unitRepository.isEmpty()) {
            new StandardConversionDataInitializer(sqlExecutor).initialize();
        }

        this.botMessageFormatter = new BotMessageFormatter();
        this.stateService = new ConversionStateService();
        this.keyboardFactory = new KeyboardFactory(unitRepository);

        this.currencyRateService = new CurrencyRateService(unitRepository, rateRepository);
        this.currencyConverter = new CurrencyConverter(
                rateRepository,
                currencyRateService::lastUpdated,
                unitRepository
        );
        this.lengthConverter = new LengthConverter(rateRepository, unitRepository);
        this.weightConverter = new WeightConverter(rateRepository, unitRepository);
        this.temperatureConverter = new TemperatureConverter(rateRepository, unitRepository);
        this.customConverter = new CustomConverter(customConversionRepository, currencyConverter);

        this.clientInputParser = new ClientInputParser(unitRepository);
        this.botService = new BotService(
                currencyConverter,
                lengthConverter,
                weightConverter,
                temperatureConverter,
                customConverter,
                clientInputParser,
                botMessageFormatter,
                historyRepository
        );

        this.conversionDataService = new ConversionDataService(
                customConversionRepository,
                unitRepository
        );

        this.historyDataService = new HistoryDataService(historyRepository);

        this.textProcessor = new TextProcessor(
                stateService,
                keyboardFactory,
                botService,
                botMessageFormatter,
                conversionDataService,
                historyDataService,
                customConverter
        );

        this.actionProcessor = new ActionProcessor(
                stateService,
                keyboardFactory,
                botService,
                conversionDataService,
                historyDataService
        );
    }

    public void start() {
        currencyRateService.start();
    }

    public void close() {
        sqlExecutor.close();
    }
}
