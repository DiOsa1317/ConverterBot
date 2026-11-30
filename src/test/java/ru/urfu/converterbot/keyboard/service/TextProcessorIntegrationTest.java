package ru.urfu.converterbot.keyboard.service;

import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.db.IntegrationTestBase;
import ru.urfu.converterbot.keyboard.models.ChatContext;
import ru.urfu.converterbot.keyboard.models.State;
import ru.urfu.converterbot.service.models.ConversionHistory;
import ru.urfu.converterbot.service.models.CustomConversion;
import java.time.format.DateTimeFormatter;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Интеграционные тесты текстового сценария через TextProcessor.
 */
class TextProcessorIntegrationTest extends IntegrationTestBase {

    /**
     * Проверяет полный сценарий добавления пользовательской конверсии.
     */
    @Test
    void addsCustomConversion() {
        stateService.updateContext(1L, new ChatContext(State.AWAITING_CUSTOM_FROM, null, null, null, null));

        var fromReply = textProcessor.handle(1L, "cookie");
        assertEquals("Отлично. Теперь укаэжите целевую единицу (например, calorie).", fromReply.text());

        var toReply = textProcessor.handle(1L, "calorie");
        assertEquals("Укажите курс: сколько calorie содержится в 1 cookie?", toReply.text());

        var rateReply = textProcessor.handle(1L, "300");
        assertEquals("Готово! 1 cookie = 300 calorie\nИспользуйте кнопки меню для выбора типа перевода.", rateReply.text());

        var saved = customRepository.findByChatIdFromAndAndTo(1L, "cookie", "calorie");
        assertTrue(saved.isPresent());
        assertEquals(0, new BigDecimal("300").compareTo(saved.get().rate()));
    }

    /**
     * Проверяет конвертацию по сохранённому пользовательскому курсу.
     */
    @Test
    void convertsCustomUnit() {
        customRepository.save(new CustomConversion("cookie", "calorie", new BigDecimal("300"), 1L));

        var reply = textProcessor.handle(1L, "10 cookie to calorie");

        assertEquals("10.0000 cookie = 3000.0000 calorie\nИспользуйте кнопки меню для выбора типа перевода.", reply.text());
    }

    /**
     * Проверяет возврат ошибки при неизвестной единице.
     */
    @Test
    void returnsErrorForUnknownUnit() {
        var reply = textProcessor.handle(1L, "10 foo to bar");

        assertEquals(new ru.urfu.converterbot.service.BotMessageFormatter().unexpectedError() + System.lineSeparator() + "Используйте кнопки меню для выбора типа перевода.", reply.text());
    }

    /**
     * Проверяет, что после конверсии история содержит запись.
     */
    @Test
    void historyContainsConversionAfterRequest() {
        textProcessor.handle(1L, "10 USD to RUB");

        var reply = textProcessor.handle(1L, "/history");

        var historyEntry = historyRepository.findPage(1L, 5, 0).get(0);
        var formatter = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");
        var expectedHistory = "Ваша история переводов (страница 1 из 1):\n\n" +
                "1. 10 USD to RUB → 10.0000 USD = 843.4140 RUB   (" +
                historyEntry.createdAt().format(formatter) + ")\n";
        assertEquals(expectedHistory, reply.text());
    }
}
