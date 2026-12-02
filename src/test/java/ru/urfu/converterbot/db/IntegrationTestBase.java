package ru.urfu.converterbot.db;

import org.junit.jupiter.api.BeforeEach;
import ru.urfu.converterbot.keyboard.service.ActionProcessor;
import ru.urfu.converterbot.keyboard.service.ConversionStateService;
import ru.urfu.converterbot.keyboard.service.TextProcessor;
import ru.urfu.converterbot.service.BotService;

public abstract class IntegrationTestBase extends DatabaseTestBase {

    protected ConversionStateService stateService;
    protected BotService botService;
    protected TextProcessor textProcessor;
    protected ActionProcessor actionProcessor;

    @BeforeEach
    void initIntegration() {
        stateService = context.stateService;
        botService = context.botService;
        textProcessor = botLogic.getTextProcessor();
        actionProcessor = botLogic.getActionProcessor();
    }
}
