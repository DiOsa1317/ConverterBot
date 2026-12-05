package ru.urfu.converterbot.service.converters;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionRateRepository;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionUnitRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Тесты для TemperatureConverter. */
public class TemperatureConverterTest {

    private TemperatureConverter converter;
    private FakeConversionUnitRepository unitRepository;

    @BeforeEach
    void setUp() {
        var repository = new FakeConversionRateRepository();
        unitRepository = new FakeConversionUnitRepository();

        var celsius = new ConversionUnit(1L, null, "CELSIUS", "Градус Цельсия", "TEMPERATURE", List.of());
        var fahrenheit = new ConversionUnit(2L, null, "FAHRENHEIT", "Градус Фаренгейта", "TEMPERATURE", List.of());
        var kelvin = new ConversionUnit(3L, null, "KELVIN", "Кельвин", "TEMPERATURE", List.of());
        unitRepository.save(celsius);
        unitRepository.save(fahrenheit);
        unitRepository.save(kelvin);

        saveRate(repository, "CELSIUS", "FAHRENHEIT", "1.8", "32");
        saveRate(repository, "FAHRENHEIT", "CELSIUS",
                "0.5555555556", "-17.7777777778");

        saveRate(repository, "CELSIUS", "KELVIN", "1", "273.15");
        saveRate(repository, "KELVIN", "CELSIUS", "1", "-273.15");

        saveRate(repository, "KELVIN", "FAHRENHEIT", "1.8", "-459.67");

        converter = new TemperatureConverter(repository, unitRepository);
    }

    private void saveRate(
            FakeConversionRateRepository repository,
            String fromCode,
            String toCode,
            String multiplier,
            String offset
    ) {
        repository.saveOrUpdate(new ConversionRate(
                fromCode,
                toCode,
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
            String fromCode,
            String toCode,
            BigDecimal expected
    ) {
        ConversionUnit from = unitRepository.findByCode(fromCode)
                .orElseThrow(() -> new IllegalArgumentException("Unknown unit: " + fromCode));
        ConversionUnit to = unitRepository.findByCode(toCode)
                .orElseThrow(() -> new IllegalArgumentException("Unknown unit: " + toCode));

        BigDecimal result = converter.convert(value, from, to)
                .setScale(4, RoundingMode.HALF_UP);

        assertEquals(0, expected.compareTo(result),
                () -> "Ожидалось: " + expected + ", но получено: " + result);
    }

    @Test
    @DisplayName("Перевод одинаковых единиц возвращает исходное значение")
    void shouldReturnSameValueForSameUnit() {
        BigDecimal inputValue = new BigDecimal("37.5");

        ConversionUnit celsius = unitRepository.findByCode("CELSIUS").orElseThrow();

        BigDecimal result = converter.convert(
                inputValue,
                celsius,
                celsius
        );

        assertEquals(0, inputValue.compareTo(result));
    }
}
