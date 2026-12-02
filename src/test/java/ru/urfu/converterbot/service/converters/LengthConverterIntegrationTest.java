package ru.urfu.converterbot.service.converters;

import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.db.DatabaseTestBase;
import ru.urfu.converterbot.domain.models.ConversionUnit;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Интеграционные тесты конвертера длины с реальной БД.
 */
class LengthConverterIntegrationTest extends DatabaseTestBase {

    /**
     * Проверяет перевод 1000 метров в 1 километр.
     */
    @Test
    void convertsMetersToKilometers() {
        var converter = new LengthConverter(rateRepository, unitRepository);

        ConversionUnit meter = unitRepository.findByCode("m").orElseThrow();
        ConversionUnit kilometer = unitRepository.findByCode("km").orElseThrow();

        BigDecimal result = converter.convert(new BigDecimal("1000"), meter, kilometer);

        assertEquals(0, new BigDecimal("1").compareTo(result));
    }

    /**
     * Проверяет перевод 1 километра в метры.
     */
    @Test
    void convertsKilometersToMeters() {
        var converter = new LengthConverter(rateRepository, unitRepository);

        ConversionUnit kilometer = unitRepository.findByCode("km").orElseThrow();
        ConversionUnit meter = unitRepository.findByCode("m").orElseThrow();

        BigDecimal result = converter.convert(new BigDecimal("1"), kilometer, meter);

        assertEquals(0, new BigDecimal("1000").compareTo(result));
    }

    /**
     * Проверяет, что одинаковые единицы возвращают исходное значение.
     */
    @Test
    void convertsSameLengthToItself() {
        var converter = new LengthConverter(rateRepository, unitRepository);

        ConversionUnit meter = unitRepository.findByCode("m").orElseThrow();

        BigDecimal result = converter.convert(new BigDecimal("25"), meter, meter);

        assertEquals(0, new BigDecimal("25").compareTo(result));
    }

    /**
     * Проверяет базовую единицу конвертера.
     */
    @Test
    void baseUnitIsMeter() {
        var converter = new LengthConverter(rateRepository, unitRepository);

        ConversionUnit meter = unitRepository.findByCode("m").orElseThrow();

        assertEquals(meter, converter.baseUnit());
    }
}
