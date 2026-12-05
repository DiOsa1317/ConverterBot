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
import java.math.RoundingMode;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Тесты для CurrencyConverter. */
public class CurrencyConverterTest {

    private CurrencyConverter currencyConverter;
    private FakeConversionUnitRepository unitRepository;

    @BeforeEach
    void setUp() {
        var rateRepository = new FakeConversionRateRepository();
        unitRepository = new FakeConversionUnitRepository();

        var usd = new ConversionUnit(1L, null, "USD", "Доллар США", "CURRENCY", List.of());
        var rub = new ConversionUnit(2L, null, "RUB", "Российский рубль", "CURRENCY", List.of());
        var kzt = new ConversionUnit(3L, null, "KZT", "Казахстанский тенге", "CURRENCY", List.of());
        var cny = new ConversionUnit(4L, null, "CNY", "Китайский юань", "CURRENCY", List.of());
        var eur = new ConversionUnit(5L, null, "EUR", "Евро", "CURRENCY", List.of());
        unitRepository.save(usd);
        unitRepository.save(rub);
        unitRepository.save(kzt);
        unitRepository.save(cny);
        unitRepository.save(eur);

        saveRate(rateRepository, "USD", "RUB", "84.3414");
        saveRate(rateRepository, "RUB", "USD",
                BigDecimal.ONE.divide(new BigDecimal("84.3414"), 20, RoundingMode.HALF_UP)
                        .toPlainString());

        saveRate(rateRepository, "USD", "KZT", "44.1578010471");
        saveRate(rateRepository, "CNY", "RUB", "12.5355");

        currencyConverter = new CurrencyConverter(rateRepository, () -> null, unitRepository);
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
            "10, USD, RUB, 843.414",
            "84.3414, RUB, USD, 1.0000000000",
            "100, USD, KZT, 4415.7801047100",
            "1, CNY, RUB, 12.5355",
            "50, EUR, EUR, 50"
    })
    @DisplayName("Правильно конвертирует валюты")
    void shouldConvertCurrency(
            BigDecimal value,
            String fromCode,
            String toCode,
            BigDecimal expected
    ) {
        ConversionUnit from = unitRepository.findByCode(fromCode)
                .orElseThrow(() -> new IllegalArgumentException("Unknown unit: " + fromCode));
        ConversionUnit to = unitRepository.findByCode(toCode)
                .orElseThrow(() -> new IllegalArgumentException("Unknown unit: " + toCode));

        BigDecimal result = currencyConverter.convert(value, from, to);

        assertEquals(0, expected.compareTo(result),
                () -> "Ожидалось: " + expected + ", но получено: " + result);
    }
}
