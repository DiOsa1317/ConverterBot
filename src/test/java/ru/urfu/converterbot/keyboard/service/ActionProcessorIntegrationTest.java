package ru.urfu.converterbot.keyboard.service;

import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.db.IntegrationTestBase;
import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.models.CustomConversion;
import ru.urfu.converterbot.keyboard.models.State;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Интеграционные тесты обработки нажатий кнопок через ActionProcessor.
 */
class ActionProcessorIntegrationTest extends IntegrationTestBase {

    /**
     * Проверяет открытие меню кастомных конверсий.
     */
    @Test
    void opensCustomConversionsMenu() {
        var reply = actionProcessor.handle(1L, "CUSTOM_CONVERSIONS");

        assertEquals("Прямые конверсии кастомных единиц", reply.text());
        assertNotNull(reply.keyboard());
    }

    /**
     * Проверяет переход к добавлению кастомной конверсии.
     */
    @Test
    void startsAddingCustomConversion() {
        var reply = actionProcessor.handle(1L, "ADD_CUSTOM_CONV");

        assertEquals("Шаг 1. Назовите исходную единицу (только латиница и _):", reply.text());
    }

    /**
     * Проверяет сообщение при отсутствии кастомных конверсий.
     */
    @Test
    void showsEmptyListMessage() {
        var reply = actionProcessor.handle(1L, "LIST_CUSTOM_CONV");

        assertEquals("Конверсий пока нет.", reply.text());
    }

    /**
     * Проверяет отображение списка кастомных конверсий.
     */
    @Test
    void showsCustomConversionList() {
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

        var reply = actionProcessor.handle(1L, "LIST_CUSTOM_CONV");

        assertEquals("Ваши конверсии:", reply.text());
        assertNotNull(reply.keyboard());
    }

    /**
     * Проверяет переход к конвертации кастомной единицы.
     */
    @Test
    void startsCustomConversion() {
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

        var reply = actionProcessor.handle(1L, "CONVERT_CUSTOM:" + fromId + ":" + toId);

        assertEquals("Введите число для конвертации cookie в calorie:", reply.text());
        assertEquals(State.AWAITING_CUSTOM_CONVERT_NUMBER, stateService.getChatContext(1L).state());
    }

    /**
     * Проверяет удаление кастомной конверсии.
     */
    @Test
    void deletesCustomConversion() {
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

        var reply = actionProcessor.handle(1L, "DELETE_CUSTOM_CONV:" + fromId + ":" + toId);

        assertEquals("Кастомная конверсия удалена.", reply.text());
        assertTrue(customRepository.findByChatIdFromAndAndTo(1L, fromId, toId).isEmpty());
    }

    /**
     * Проверяет переход к обновлению курса кастомной конверсии.
     */
    @Test
    void startsUpdatingCustomConversion() {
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

        var reply = actionProcessor.handle(1L, "UPDATE_CUSTOM_CONV:" + fromId + ":" + toId);

        assertEquals("Введите число для обновления курса cookie в calorie:", reply.text());
        assertEquals(State.AWAITING_UPDATE_CUSTOM_RATE, stateService.getChatContext(1L).state());
    }

    /**
     * Проверяет сообщение при пустой истории.
     */
    @Test
    void showsEmptyHistory() {
        var reply = actionProcessor.handle(1L, "HISTORY");

        assertEquals("История конвертаций пока пуста.", reply.text());
    }

    /**
     * Проверяет отображение истории после конверсии.
     */
    @Test
    void showsHistoryAfterConversion() {
        historyRepository.save(1L, "10 USD to RUB", "10.0000 USD = 843.4140 RUB");

        var reply = actionProcessor.handle(1L, "HISTORY");

        var historyEntry = historyRepository.findPage(1L, 5, 0).iterator().next();
        var formatter = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");
        var expectedHistory = "Ваша история переводов (страница 1 из 1):\n\n" +
                "1. 10 USD to RUB → 10.0000 USD = 843.4140 RUB   (" +
                historyEntry.createdAt().format(formatter) + ")\n";
        assertEquals(expectedHistory, reply.text());
    }

    /**
     * Проверяет очистку истории.
     */
    @Test
    void clearsHistory() {
        historyRepository.save(1L, "10 USD to RUB", "result");

        var reply = actionProcessor.handle(1L, "HISTORY_CLEAR");

        assertEquals("История конвертаций очищена.", reply.text());
        assertEquals(0, historyRepository.count(1L));
    }

    /**
     * Проверяет возврат в главное меню.
     */
    @Test
    void returnsToMenu() {
        var reply = actionProcessor.handle(1L, "MENU");

        assertNotNull(reply.keyboard());
    }
}
