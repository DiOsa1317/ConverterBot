package ru.urfu.converterbot.service.converters;

import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.db.DatabaseTestBase;
import ru.urfu.converterbot.domain.models.ConversionUnit;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Интеграционные тесты конвертера массы с реальной БД.
 */
class WeightConverterIntegrationTest extends DatabaseTestBase {

    /**
     * Проверяет перевод 1000 грамм в 1 килограмм.
     */
    @Test
    void convertsGramsToKilograms() {
        var converter = new WeightConverter(rateRepository, unitRepository);

        ConversionUnit gram = unitRepository.findByCode("g").orElseThrow();
        ConversionUnit kilogram = unitRepository.findByCode("kg").orElseThrow();

        BigDecimal result = converter.convert(new BigDecimal("1000"), gram, kilogram);

        assertEquals(0, new BigDecimal("1").compareTo(result));
    }

    /**
     * Проверяет перевод 1 килограмма в граммы.
     */
    @Test
    void convertsKilogramsToGrams() {
        var converter = new WeightConverter(rateRepository, unitRepository);

        ConversionUnit kilogram = unitRepository.findByCode("kg").orElseThrow();
        ConversionUnit gram = unitRepository.findByCode("g").orElseThrow();

        BigDecimal result = converter.convert(new BigDecimal("1"), kilogram, gram);

        assertEquals(0, new BigDecimal("1000").compareTo(result));
    }

    /**
     * Проверяет, что одинаковые единицы возвращают исходное значение.
     */
    @Test
    void convertsSameWeightToItself() {
        var converter = new WeightConverter(rateRepository, unitRepository);

        ConversionUnit kilogram = unitRepository.findByCode("kg").orElseThrow();

        BigDecimal result = converter.convert(new BigDecimal("25"), kilogram, kilogram);

        assertEquals(0, new BigDecimal("25").compareTo(result));
    }

    /**
     * Проверяет базовую единицу конвертера.
     */
    @Test
    void baseUnitIsKilogram() {
        var converter = new WeightConverter(rateRepository, unitRepository);

        ConversionUnit kilogram = unitRepository.findByCode("kg").orElseThrow();

        assertEquals(kilogram, converter.baseUnit());
    }
}
