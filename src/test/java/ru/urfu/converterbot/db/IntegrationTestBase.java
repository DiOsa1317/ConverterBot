package ru.urfu.converterbot.db;

import org.junit.jupiter.api.BeforeEach;
import ru.urfu.converterbot.keyboard.KeyboardFactory;
import ru.urfu.converterbot.keyboard.service.ActionProcessor;
import ru.urfu.converterbot.keyboard.service.ConversionStateService;
import ru.urfu.converterbot.keyboard.service.TextProcessor;
import ru.urfu.converterbot.service.BotService;
import ru.urfu.converterbot.service.ClientInputParser;
import ru.urfu.converterbot.service.MessageFormatter;
import ru.urfu.converterbot.service.converters.*;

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
        stateService = context.stateService;
        keyboardFactory = context.keyboardFactory;
        messageFormatter = context.botMessageFormatter;
        parser = context.clientInputParser;
        currencyConverter = context.currencyConverter;
        lengthConverter = context.lengthConverter;
        weightConverter = context.weightConverter;
        temperatureConverter = context.temperatureConverter;
        customConverter = context.customConverter;
        botService = context.botService;
        textProcessor = context.textProcessor;
        actionProcessor = context.actionProcessor;
    }
}
