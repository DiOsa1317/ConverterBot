package ru.urfu.converterbot.db.repository;

import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.db.DatabaseTestBase;
import ru.urfu.converterbot.domain.models.ConversionRate;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты репозитория коэффициентов конвертации {@link ConversionRateRepositoryImpl}.
 */
class ConversionRateRepositoryImplTest extends DatabaseTestBase {

    /**
     * Проверяет поиск существующего коэффициента по кодам единиц.
     */
    @Test
    void findByCodesReturnsSeededRate() {
        var rate = rateRepository.findByCodes("USD", "RUB");

        assertTrue(rate.isPresent());
        assertEquals("USD", rate.get().fromCode());
        assertEquals("RUB", rate.get().toCode());
        assertEquals(0, new BigDecimal("84.3414").compareTo(rate.get().multiplier()));
    }

    /**
     * Проверяет, что для неизвестной пары единиц возвращается пустой Optional.
     */
    @Test
    void findByCodesReturnsEmptyForUnknownPair() {
        assertTrue(rateRepository.findByCodes("XXX", "YYY").isEmpty());
    }

    /**
     * Проверяет получение полного списка коэффициентов после инициализации.
     */
    @Test
    void findAllReturnsSeededRates() {
        var rates = rateRepository.findAll();

        assertFalse(rates.isEmpty());
        assertTrue(rates.stream().anyMatch(rate ->
                rate.fromCode().equals("USD") && rate.toCode().equals("RUB")));
    }

    /**
     * Проверяет обновление существующего коэффициента через saveOrUpdate.
     */
    @Test
    void saveOrUpdateUpdatesExistingRate() {
        var updated = new ConversionRate(
                "USD",
                "RUB",
                new BigDecimal("90.0000000000"),
                BigDecimal.ZERO
        );

        assertTrue(rateRepository.saveOrUpdate(updated));

        var found = rateRepository.findByCodes("USD", "RUB");
        assertTrue(found.isPresent());
        assertEquals(0, new BigDecimal("90.0000000000").compareTo(found.get().multiplier()));
    }

    /**
     * Проверяет пакетное обновление нескольких коэффициентов через saveAll.
     */
    @Test
    void saveAllMergesMultipleRates() {
        var rates = List.of(
                new ConversionRate("USD", "RUB", new BigDecimal("91.0000000000"), BigDecimal.ZERO),
                new ConversionRate("EUR", "RUB", new BigDecimal("96.0000000000"), BigDecimal.ZERO)
        );

        assertTrue(rateRepository.saveAll(rates));

        assertEquals(0, new BigDecimal("91.0000000000").compareTo(
                rateRepository.findByCodes("USD", "RUB").orElseThrow().multiplier()));
        assertEquals(0, new BigDecimal("96.0000000000").compareTo(
                rateRepository.findByCodes("EUR", "RUB").orElseThrow().multiplier()));
    }

    /**
     * Проверяет сохранение коэффициента температуры со смещением.
     */
    @Test
    void seededTemperatureRateHasOffset() {
        var rate = rateRepository.findByCodes("°C", "°F");

        assertTrue(rate.isPresent());
        assertEquals(0, new BigDecimal("1.8").compareTo(rate.get().multiplier()));
        assertEquals(0, new BigDecimal("32").compareTo(rate.get().offsetValue()));
    }
}
