package ru.urfu.converterbot.service.converters;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.service.models.WeightType;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionRateRepository;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Тесты для WeightConverter. */
public class WeightConverterTest {

    private WeightConverter converter;

    @BeforeEach
    void setUp() {
        var repository = new FakeConversionRateRepository();

        saveRate(repository, WeightType.KILOGRAM, WeightType.POUND, "2.2046226218");
        saveRate(repository, WeightType.POUND, WeightType.KILOGRAM, "0.45359237");
        saveRate(repository, WeightType.GRAM, WeightType.KILOGRAM, "0.001");
        saveRate(repository, WeightType.TON, WeightType.KILOGRAM, "1000");
        saveRate(repository, WeightType.KILOGRAM, WeightType.GRAM, "1000");

        converter = new WeightConverter(repository);
    }

    private void saveRate(
            FakeConversionRateRepository repository,
            WeightType from,
            WeightType to,
            String multiplier
    ) {
        repository.saveOrUpdate(new ConversionRate(
                from.getCode(),
                to.getCode(),
                new BigDecimal(multiplier),
                BigDecimal.ZERO
        ));
    }

    @ParameterizedTest(name = "{0} {1} -> {2} = {3}")
    @CsvSource({
            "1, KILOGRAM, POUND, 2.2046226218",
            "1, POUND, KILOGRAM, 0.45359237",
            "1000, GRAM, KILOGRAM, 1",
            "1, TON, KILOGRAM, 1000",
            "5, KILOGRAM, GRAM, 5000"
    })
    @DisplayName("Правильно переводит единицы массы")
    void shouldConvertWeight(
            BigDecimal value,
            String from,
            String to,
            BigDecimal expected
    ) {
        BigDecimal result = converter.convert(
                value,
                WeightType.valueOf(from),
                WeightType.valueOf(to)
        );

        assertEquals(0, expected.compareTo(result),
                () -> "Ожидалось: " + expected + ", но получено: " + result);
    }
}