package ru.urfu.converterbot.service.converters;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionRateRepository;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionUnitRepository;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Тесты для WeightConverter. */
public class WeightConverterTest {

    private WeightConverter converter;
    private FakeConversionUnitRepository unitRepository;

    @BeforeEach
    void setUp() {
        var repository = new FakeConversionRateRepository();
        unitRepository = new FakeConversionUnitRepository();

        var kilogram = new ConversionUnit(1L, null, "KILOGRAM", "Килограмм", "WEIGHT", List.of());
        var gram = new ConversionUnit(2L, null, "GRAM", "Грамм", "WEIGHT", List.of());
        var ton = new ConversionUnit(3L, null, "TON", "Тонна", "WEIGHT", List.of());
        var pound = new ConversionUnit(4L, null, "POUND", "Фунт", "WEIGHT", List.of());
        unitRepository.save(kilogram);
        unitRepository.save(gram);
        unitRepository.save(ton);
        unitRepository.save(pound);

        saveRate(repository, "KILOGRAM", "POUND", "2.2046226218");
        saveRate(repository, "POUND", "KILOGRAM", "0.45359237");
        saveRate(repository, "GRAM", "KILOGRAM", "0.001");
        saveRate(repository, "TON", "KILOGRAM", "1000");
        saveRate(repository, "KILOGRAM", "GRAM", "1000");

        converter = new WeightConverter(repository, unitRepository);
    }

    private void saveRate(
            FakeConversionRateRepository repository,
            String fromCode,
            String toCode,
            String multiplier
    ) {
        repository.saveOrUpdate(new ConversionRate(
                fromCode,
                toCode,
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
            String fromCode,
            String toCode,
            BigDecimal expected
    ) {
        ConversionUnit from = unitRepository.findByCode(fromCode)
                .orElseThrow(() -> new IllegalArgumentException("Unknown unit: " + fromCode));
        ConversionUnit to = unitRepository.findByCode(toCode)
                .orElseThrow(() -> new IllegalArgumentException("Unknown unit: " + toCode));

        BigDecimal result = converter.convert(value, from, to);

        assertEquals(0, expected.compareTo(result),
                () -> "Ожидалось: " + expected + ", но получено: " + result);
    }
}
