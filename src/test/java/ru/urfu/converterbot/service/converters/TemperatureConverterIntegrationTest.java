package ru.urfu.converterbot.service.converters;

import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.db.DatabaseTestBase;
import ru.urfu.converterbot.domain.models.ConversionUnit;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Интеграционные тесты конвертера температуры с реальной БД.
 */
class TemperatureConverterIntegrationTest extends DatabaseTestBase {

    /**
     * Проверяет перевод 0 °C в 32 °F.
     */
    @Test
    void convertsCelsiusToFahrenheit() {
        var converter = new TemperatureConverter(rateRepository, unitRepository);

        ConversionUnit celsius = unitRepository.findByCode("°C").orElseThrow();
        ConversionUnit fahrenheit = unitRepository.findByCode("°F").orElseThrow();

        BigDecimal result = converter.convert(new BigDecimal("0"), celsius, fahrenheit);

        assertEquals(0, new BigDecimal("32").compareTo(result));
    }

    /**
     * Проверяет перевод 100 °C в 212 °F.
     */
    @Test
    void convertsOneHundredCelsiusToFahrenheit() {
        var converter = new TemperatureConverter(rateRepository, unitRepository);

        ConversionUnit celsius = unitRepository.findByCode("°C").orElseThrow();
        ConversionUnit fahrenheit = unitRepository.findByCode("°F").orElseThrow();

        BigDecimal result = converter.convert(new BigDecimal("100"), celsius, fahrenheit);

        assertEquals(0, new BigDecimal("212").compareTo(result));
    }

    /**
     * Проверяет перевод 0 °C в 273.15 K.
     */
    @Test
    void convertsCelsiusToKelvin() {
        var converter = new TemperatureConverter(rateRepository, unitRepository);

        ConversionUnit celsius = unitRepository.findByCode("°C").orElseThrow();
        ConversionUnit kelvin = unitRepository.findByCode("K").orElseThrow();

        BigDecimal result = converter.convert(new BigDecimal("0"), celsius, kelvin);

        assertEquals(0, new BigDecimal("273.15").compareTo(result));
    }

    /**
     * Проверяет, что одинаковые единицы возвращают исходное значение.
     */
    @Test
    void convertsSameTemperatureToItself() {
        var converter = new TemperatureConverter(rateRepository, unitRepository);

        ConversionUnit celsius = unitRepository.findByCode("°C").orElseThrow();

        BigDecimal result = converter.convert(new BigDecimal("25"), celsius, celsius);

        assertEquals(0, new BigDecimal("25").compareTo(result));
    }

    /**
     * Проверяет базовую единицу конвертера.
     */
    @Test
    void baseUnitIsCelsius() {
        var converter = new TemperatureConverter(rateRepository, unitRepository);

        ConversionUnit celsius = unitRepository.findByCode("°C").orElseThrow();

        assertEquals(celsius, converter.baseUnit());
    }
}
