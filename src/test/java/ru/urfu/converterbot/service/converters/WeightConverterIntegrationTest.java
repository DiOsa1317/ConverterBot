package ru.urfu.converterbot.service.converters;

import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.db.DatabaseTestBase;
import ru.urfu.converterbot.service.models.WeightType;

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
        var converter = new WeightConverter(rateRepository);

        BigDecimal result = converter.convert(new BigDecimal("1000"), WeightType.GRAM, WeightType.KILOGRAM);

        assertEquals(0, new BigDecimal("1").compareTo(result));
    }

    /**
     * Проверяет перевод 1 килограмма в граммы.
     */
    @Test
    void convertsKilogramsToGrams() {
        var converter = new WeightConverter(rateRepository);

        BigDecimal result = converter.convert(new BigDecimal("1"), WeightType.KILOGRAM, WeightType.GRAM);

        assertEquals(0, new BigDecimal("1000").compareTo(result));
    }

    /**
     * Проверяет, что одинаковые единицы возвращают исходное значение.
     */
    @Test
    void convertsSameWeightToItself() {
        var converter = new WeightConverter(rateRepository);

        BigDecimal result = converter.convert(new BigDecimal("25"), WeightType.KILOGRAM, WeightType.KILOGRAM);

        assertEquals(0, new BigDecimal("25").compareTo(result));
    }

    /**
     * Проверяет базовую единицу конвертера.
     */
    @Test
    void baseUnitIsKilogram() {
        var converter = new WeightConverter(rateRepository);

        assertEquals(WeightType.KILOGRAM, converter.baseUnit());
    }
}
