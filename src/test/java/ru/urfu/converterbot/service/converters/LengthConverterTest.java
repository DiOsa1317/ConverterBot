package ru.urfu.converterbot.service.converters;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.service.models.LengthType;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionRateRepository;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Тесты для LengthConverter. */
public class LengthConverterTest {

    private LengthConverter converter;

    @BeforeEach
    void setUp() {
        var repository = new FakeConversionRateRepository();

        saveRate(repository, LengthType.KILOMETER, LengthType.MILE, "0.6213711922");
        saveRate(repository, LengthType.MILE, LengthType.KILOMETER, "1.609344");
        saveRate(repository, LengthType.METER, LengthType.CENTIMETER, "100");
        saveRate(repository, LengthType.CENTIMETER, LengthType.METER, "0.01");
        saveRate(repository, LengthType.INCH, LengthType.CENTIMETER, "2.54");
        saveRate(repository, LengthType.INCH, LengthType.METER, "0.0254");

        converter = new LengthConverter(repository);
    }

    private void saveRate(
            FakeConversionRateRepository repository,
            LengthType from,
            LengthType to,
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
            String from,
            String to,
            BigDecimal expected
    ) {
        BigDecimal result = converter.convert(
                value,
                LengthType.valueOf(from),
                LengthType.valueOf(to)
        );

        assertEquals(0, expected.compareTo(result),
                () -> "Ожидалось: " + expected + ", но получено: " + result);
    }
}