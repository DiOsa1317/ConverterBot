package ru.urfu.converterbot.service.converters;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.service.models.TemperatureType;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionRateRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Тесты для TemperatureConverter. */
public class TemperatureConverterTest {

    private TemperatureConverter converter;

    @BeforeEach
    void setUp() {
        var repository = new FakeConversionRateRepository();

        saveRate(repository, TemperatureType.CELSIUS, TemperatureType.FAHRENHEIT, "1.8", "32");
        saveRate(repository, TemperatureType.FAHRENHEIT, TemperatureType.CELSIUS,
                "0.5555555556", "-17.7777777778");

        saveRate(repository, TemperatureType.CELSIUS, TemperatureType.KELVIN, "1", "273.15");
        saveRate(repository, TemperatureType.KELVIN, TemperatureType.CELSIUS, "1", "-273.15");

        saveRate(repository, TemperatureType.KELVIN, TemperatureType.FAHRENHEIT, "1.8", "-459.67");

        converter = new TemperatureConverter(repository);
    }

    private void saveRate(
            FakeConversionRateRepository repository,
            TemperatureType from,
            TemperatureType to,
            String multiplier,
            String offset
    ) {
        repository.saveOrUpdate(new ConversionRate(
                from.getCode(),
                to.getCode(),
                new BigDecimal(multiplier),
                new BigDecimal(offset)
        ));
    }

    @ParameterizedTest(name = "{0} {1} -> {2} = {3}")
    @CsvSource({
            "0, CELSIUS, FAHRENHEIT, 32",
            "20, CELSIUS, FAHRENHEIT, 68",
            "-40, CELSIUS, FAHRENHEIT, -40",
            "100, CELSIUS, FAHRENHEIT, 212",
            "212, FAHRENHEIT, CELSIUS, 100",
            "32, FAHRENHEIT, CELSIUS, 0",
            "0, CELSIUS, KELVIN, 273.15",
            "0, KELVIN, CELSIUS, -273.15",
            "300, KELVIN, CELSIUS, 26.85",
            "0, KELVIN, FAHRENHEIT, -459.67"
    })
    @DisplayName("Переводит температуру между шкалами")
    void shouldConvertTemperature(
            BigDecimal value,
            String from,
            String to,
            BigDecimal expected
    ) {
        BigDecimal result = converter.convert(
                value,
                TemperatureType.valueOf(from),
                TemperatureType.valueOf(to)
        ).setScale(4, RoundingMode.HALF_UP);

        assertEquals(0, expected.compareTo(result),
                () -> "Ожидалось: " + expected + ", но получено: " + result);
    }

    @Test
    @DisplayName("Перевод одинаковых единиц возвращает исходное значение")
    void shouldReturnSameValueForSameUnit() {
        BigDecimal inputValue = new BigDecimal("37.5");

        BigDecimal result = converter.convert(
                inputValue,
                TemperatureType.CELSIUS,
                TemperatureType.CELSIUS
        );

        assertEquals(0, inputValue.compareTo(result));
    }
}