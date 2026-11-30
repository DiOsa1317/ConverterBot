package ru.urfu.converterbot.service;

import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.db.IntegrationTestBase;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Интеграционные тесты прямых текстовых запросов через BotService.
 */
class BotServiceIntegrationTest extends IntegrationTestBase {

    /**
     * Проверяет конвертацию валюты.
     */
    @Test
    void convertsCurrency() {
        String result = botService.processBotResponse(1L, "10 USD to RUB");

        assertEquals("10.0000 USD = 843.4140 RUB", result);
    }

    /**
     * Проверяет конвертацию длины.
     */
    @Test
    void convertsLength() {
        String result = botService.processBotResponse(1L, "5 km to m");

        assertEquals("5.0000 km = 5000.0000 m", result);
    }

    /**
     * Проверяет конвертацию температуры со смещением.
     */
    @Test
    void convertsTemperature() {
        String result = botService.processBotResponse(1L, "0 °C to °F");

        assertEquals("0.0000 °C = 32.0000 °F", result);
    }

    /**
     * Проверяет ответ при неверном формате запроса.
     */
    @Test
    void returnsUnexpectedErrorForInvalidFormat() {
        String result = botService.processBotResponse(1L, "10 USD EUR");

        assertEquals(new BotMessageFormatter().unexpectedError(), result);
    }

    /**
     * Проверяет ответ при неизвестной единице измерения.
     */
    @Test
    void returnsUnexpectedErrorForUnknownUnit() {
        String result = botService.processBotResponse(1L, "10 FOO to BAR");

        assertEquals(new BotMessageFormatter().unexpectedError(), result);
    }

    /**
     * Проверяет, что успешная конверсия сохраняется в истории.
     */
    @Test
    void successfulConversionIsSavedToHistory() {
        botService.processBotResponse(1L, "10 USD to RUB");

        assertEquals(1, historyRepository.count(1L));
    }
}
