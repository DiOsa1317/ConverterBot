package ru.urfu.converterbot.service.converters;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.service.models.CurrencyType;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionRateRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Тесты для CurrencyConverter. */
public class CurrencyConverterTest {

    private CurrencyConverter currencyConverter;

    @BeforeEach
    void setUp() {
        var repository = new FakeConversionRateRepository();

        saveRate(repository, CurrencyType.USD, CurrencyType.RUB, "84.3414");
        saveRate(repository, CurrencyType.RUB, CurrencyType.USD,
                BigDecimal.ONE.divide(new BigDecimal("84.3414"), 20, RoundingMode.HALF_UP)
                        .toPlainString());

        saveRate(repository, CurrencyType.USD, CurrencyType.KZT, "44.1578010471");
        saveRate(repository, CurrencyType.CNY, CurrencyType.RUB, "12.5355");

        currencyConverter = new CurrencyConverter(repository, () -> null);
    }

    private void saveRate(
            FakeConversionRateRepository repository,
            CurrencyType from,
            CurrencyType to,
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
            "10, USD, RUB, 843.414",
            "84.3414, RUB, USD, 1.0000000000",
            "100, USD, KZT, 4415.7801047100",
            "1, CNY, RUB, 12.5355",
            "50, EUR, EUR, 50"
    })
    @DisplayName("Правильно конвертирует валюты")
    void shouldConvertCurrency(
            BigDecimal value,
            String from,
            String to,
            BigDecimal expected
    ) {
        BigDecimal result = currencyConverter.convert(
                value,
                CurrencyType.valueOf(from),
                CurrencyType.valueOf(to)
        );

        assertEquals(0, expected.compareTo(result),
                () -> "Ожидалось: " + expected + ", но получено: " + result);
    }
}