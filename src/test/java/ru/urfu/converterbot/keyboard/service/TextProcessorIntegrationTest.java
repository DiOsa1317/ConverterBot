package ru.urfu.converterbot.keyboard.service;

import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.db.IntegrationTestBase;
import ru.urfu.converterbot.keyboard.models.ChatContext;
import ru.urfu.converterbot.keyboard.models.State;
import ru.urfu.converterbot.service.models.CustomConversion;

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
        assertTrue(fromReply.text().contains("целевую единицу"));

        var toReply = textProcessor.handle(1L, "calorie");
        assertTrue(toReply.text().contains("Укажите курс"));

        var rateReply = textProcessor.handle(1L, "300");
        assertTrue(rateReply.text().contains("Готово"));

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

        assertTrue(reply.text().contains("10.0000 cookie = 3000.0000 calorie"));
    }

    /**
     * Проверяет возврат ошибки при неизвестной единице.
     */
    @Test
    void returnsErrorForUnknownUnit() {
        var reply = textProcessor.handle(1L, "10 foo to bar");

        assertTrue(reply.text().contains("Произошла непредвиденная ошибка"));
    }

    /**
     * Проверяет, что после конверсии история содержит запись.
     */
    @Test
    void historyContainsConversionAfterRequest() {
        textProcessor.handle(1L, "10 USD to RUB");

        var reply = textProcessor.handle(1L, "/history");

        assertTrue(reply.text().contains("10 USD to RUB"));
        assertTrue(reply.text().contains("10.0000 USD = 843.4140 RUB"));
    }
}
