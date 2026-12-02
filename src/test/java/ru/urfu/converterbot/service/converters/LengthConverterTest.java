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

/** Тесты для LengthConverter. */
public class LengthConverterTest {

    private LengthConverter converter;
    private FakeConversionUnitRepository unitRepository;

    @BeforeEach
    void setUp() {
        var repository = new FakeConversionRateRepository();
        unitRepository = new FakeConversionUnitRepository();

        var meter = new ConversionUnit(1L, null, "METER", "Метр", "LENGTH", List.of());
        var kilometer = new ConversionUnit(2L, null, "KILOMETER", "Километр", "LENGTH", List.of());
        var mile = new ConversionUnit(3L, null, "MILE", "Миля", "LENGTH", List.of());
        var centimeter = new ConversionUnit(4L, null, "CENTIMETER", "Сантиметр", "LENGTH", List.of());
        var inch = new ConversionUnit(5L, null, "INCH", "Дюйм", "LENGTH", List.of());
        unitRepository.save(meter);
        unitRepository.save(kilometer);
        unitRepository.save(mile);
        unitRepository.save(centimeter);
        unitRepository.save(inch);

        saveRate(repository, "KILOMETER", "MILE", "0.6213711922");
        saveRate(repository, "MILE", "KILOMETER", "1.609344");
        saveRate(repository, "METER", "CENTIMETER", "100");
        saveRate(repository, "CENTIMETER", "METER", "0.01");
        saveRate(repository, "INCH", "CENTIMETER", "2.54");
        saveRate(repository, "INCH", "METER", "0.0254");

        converter = new LengthConverter(repository, unitRepository);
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
            "1, KILOMETER, MILE, 0.6213711922",
            "1, MILE, KILOMETER, 1.609344",
            "100, METER, CENTIMETER, 10000",
            "1, CENTIMETER, METER, 0.01",
            "12, INCH, CENTIMETER, 30.48",
            "1, INCH, METER, 0.0254"
    })
    @DisplayName("Правильно переводит единицы длины")
    void shouldConvertLength(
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
