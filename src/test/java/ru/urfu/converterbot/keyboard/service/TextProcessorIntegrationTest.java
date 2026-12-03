package ru.urfu.converterbot.keyboard.service;

import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.db.IntegrationTestBase;
import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.models.CustomConversion;
import ru.urfu.converterbot.keyboard.models.ChatContext;
import ru.urfu.converterbot.keyboard.models.State;

import java.math.BigDecimal;
import java.util.List;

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
        assertEquals("Отлично. Теперь укажите целевую единицу (например, calorie).", fromReply.text());

        var toReply = textProcessor.handle(1L, "calorie");
        assertEquals("Укажите курс: сколько calorie содержится в 1 cookie?", toReply.text());

        var rateReply = textProcessor.handle(1L, "300");
        assertTrue(rateReply.text().contains("Готово"));

        // Проверяем, что конверсия сохранилась с ID единиц
        var cookieUnit = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_cookie"))
                .findFirst()
                .orElseThrow();
        var calorieUnit = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_calorie"))
                .findFirst()
                .orElseThrow();
        var saved = customRepository.findByChatIdFromAndAndTo(1L, cookieUnit.id(), calorieUnit.id());
        assertTrue(saved.isPresent());
        assertEquals(0, new BigDecimal("300").compareTo(saved.get().rate()));
    }

    /**
     * Проверяет конвертацию по сохранённому пользовательскому курсу.
     */
    @Test
    void convertsCustomUnit() {
        // Создаём кастомные единицы через репозиторий
        unitRepository.save(new ConversionUnit(0L, 1L, "c1_cookie", "cookie", "CUSTOM", List.of()));
        unitRepository.save(new ConversionUnit(0L, 1L, "c1_calorie", "calorie", "CUSTOM", List.of()));
        var fromId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_cookie"))
                .findFirst()
                .orElseThrow().id();
        var toId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_calorie"))
                .findFirst()
                .orElseThrow().id();
        customRepository.save(new CustomConversion(fromId, toId, new BigDecimal("300"), 1L));

        var reply = textProcessor.handle(1L, "10 c1_cookie to c1_calorie");

        assertTrue(reply.text().contains("10.0000 c1_cookie = 3000.0000 c1_calorie"));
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

        var historyEntry = historyRepository.findPage(1L, 5, 0).iterator().next();
        var formatter = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");
        var expectedHistory = "Ваша история переводов (страница 1 из 1):\n\n" +
                "1. 10 USD to RUB → 10.0000 USD = 843.4140 RUB   (" +
                historyEntry.createdAt().format(formatter) + ")\n";
        assertEquals(expectedHistory, reply.text());
    }
}
