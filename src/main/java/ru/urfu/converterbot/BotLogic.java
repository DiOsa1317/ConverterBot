package ru.urfu.converterbot;

import ru.urfu.converterbot.keyboard.service.ActionProcessor;
import ru.urfu.converterbot.keyboard.service.TextProcessor;

/**
 * Логика бота: только текстовый и клавиатурный процессоры.
 */
public class BotLogic {

    private final TextProcessor textProcessor;
    private final ActionProcessor actionProcessor;

    public BotLogic(TextProcessor textProcessor, ActionProcessor actionProcessor) {
        this.textProcessor = textProcessor;
        this.actionProcessor = actionProcessor;
    }

    public TextProcessor getTextProcessor() {
        return textProcessor;
    }

    public ActionProcessor getActionProcessor() {
        return actionProcessor;
    }
}
