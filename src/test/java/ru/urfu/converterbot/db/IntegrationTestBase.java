package ru.urfu.converterbot.db;

import org.junit.jupiter.api.BeforeEach;
import ru.urfu.converterbot.keyboard.KeyboardFactory;
import ru.urfu.converterbot.keyboard.service.ActionProcessor;
import ru.urfu.converterbot.keyboard.service.ConversionStateService;
import ru.urfu.converterbot.keyboard.service.TextProcessor;
import ru.urfu.converterbot.service.BotMessageFormatter;
import ru.urfu.converterbot.service.BotService;
import ru.urfu.converterbot.service.ClientInputParser;
import ru.urfu.converterbot.service.MessageFormatter;
import ru.urfu.converterbot.service.converters.CurrencyConverter;
import ru.urfu.converterbot.service.converters.CustomConverter;
import ru.urfu.converterbot.service.converters.LengthConverter;
import ru.urfu.converterbot.service.converters.TemperatureConverter;
import ru.urfu.converterbot.service.converters.WeightConverter;

import java.time.LocalDateTime;

public abstract class IntegrationTestBase extends DatabaseTestBase {

    protected ConversionStateService stateService;
    protected KeyboardFactory keyboardFactory;
    protected MessageFormatter messageFormatter;
    protected ClientInputParser parser;
    protected CurrencyConverter currencyConverter;
    protected LengthConverter lengthConverter;
    protected WeightConverter weightConverter;
    protected TemperatureConverter temperatureConverter;
    protected CustomConverter customConverter;
    protected BotService botService;
    protected TextProcessor textProcessor;
    protected ActionProcessor actionProcessor;

    @BeforeEach
    void initIntegration() {
        stateService = new ConversionStateService();
        keyboardFactory = new KeyboardFactory();
        messageFormatter = new BotMessageFormatter();

        parser = new ClientInputParser(customRepository);

        currencyConverter = new CurrencyConverter(rateRepository, () -> LocalDateTime.of(2026, 1, 1, 0, 0));
        lengthConverter = new LengthConverter(rateRepository);
        weightConverter = new WeightConverter(rateRepository);
        temperatureConverter = new TemperatureConverter(rateRepository);
        customConverter = new CustomConverter(customRepository);

        botService = new BotService(
                currencyConverter,
                lengthConverter,
                weightConverter,
                temperatureConverter,
                customConverter,
                parser,
                messageFormatter,
                historyRepository
        );

        textProcessor = new TextProcessor(
                stateService,
                keyboardFactory,
                botService,
                messageFormatter,
                customRepository,
                historyRepository
        );

        actionProcessor = new ActionProcessor(
                stateService,
                keyboardFactory,
                botService,
                customRepository,
                historyRepository
        );
    }
}
