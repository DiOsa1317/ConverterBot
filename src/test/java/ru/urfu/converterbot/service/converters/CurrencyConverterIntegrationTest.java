package ru.urfu.converterbot.service.converters;

import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.db.DatabaseTestBase;
import ru.urfu.converterbot.service.models.CurrencyType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Интеграционные тесты конвертера валют с реальной БД.
 */
class CurrencyConverterIntegrationTest extends DatabaseTestBase {

    /**
     * Проверяет конвертацию 10 USD в RUB по курсу из БД.
     */
    @Test
    void convertsUsdToRub() {
        var converter = new CurrencyConverter(rateRepository, () -> LocalDateTime.now());

        BigDecimal result = converter.convert(new BigDecimal("10"), CurrencyType.USD, CurrencyType.RUB);

        assertEquals(0, new BigDecimal("843.414").compareTo(result));
    }

    /**
     * Проверяет конвертацию 1 EUR в RUB по курсу из БД.
     */
    @Test
    void convertsEurToRub() {
        var converter = new CurrencyConverter(rateRepository, () -> LocalDateTime.now());

        BigDecimal result = converter.convert(new BigDecimal("1"), CurrencyType.EUR, CurrencyType.RUB);

        assertEquals(0, new BigDecimal("95.8709").compareTo(result));
    }

    /**
     * Проверяет, что одинаковые валюты возвращают исходное значение.
     */
    @Test
    void convertsSameCurrencyToItself() {
        var converter = new CurrencyConverter(rateRepository, () -> LocalDateTime.now());

        BigDecimal result = converter.convert(new BigDecimal("50"), CurrencyType.EUR, CurrencyType.EUR);

        assertEquals(0, new BigDecimal("50").compareTo(result));
    }

    /**
     * Проверяет базовую валюту конвертера.
     */
    @Test
    void baseUnitIsRub() {
        var converter = new CurrencyConverter(rateRepository, () -> LocalDateTime.now());

        assertEquals(CurrencyType.RUB, converter.baseUnit());
    }
}
