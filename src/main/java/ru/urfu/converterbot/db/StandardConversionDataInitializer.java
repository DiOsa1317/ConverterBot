package ru.urfu.converterbot.db;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.repository.ConversionRateRepository;
import ru.urfu.converterbot.domain.repository.ConversionUnitRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class StandardConversionDataInitializer {

    private static final int SCALE = 10;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    private static final List<String> CURRENCY_CODES =
            List.of("RUB", "EUR", "USD", "CNY", "KZT");

    private final ConversionUnitRepository unitRepository;
    private final ConversionRateRepository rateRepository;

    public StandardConversionDataInitializer(
            ConversionUnitRepository unitRepository,
            ConversionRateRepository rateRepository
    ) {
        this.unitRepository = unitRepository;
        this.rateRepository = rateRepository;
    }

    public void initialize() {
        initializeUnits();
        initializeLengthRates();
        initializeWeightRates();
        initializeTemperatureRates();
        initializeCurrencyRates();
    }

    private void initializeUnits() {
        List<ConversionUnit> units = List.of(
                new ConversionUnit(0, "RUB", "Российский рубль", "CURRENCY"),
                new ConversionUnit(0, "EUR", "Евро", "CURRENCY"),
                new ConversionUnit(0, "USD", "Доллар США", "CURRENCY"),
                new ConversionUnit(0, "CNY", "Китайский юань", "CURRENCY"),
                new ConversionUnit(0, "KZT", "Казахстанский тенге", "CURRENCY"),

                new ConversionUnit(0, "m", "Метр", "LENGTH"),
                new ConversionUnit(0, "km", "Километр", "LENGTH"),
                new ConversionUnit(0, "mi", "Миля", "LENGTH"),
                new ConversionUnit(0, "cm", "Сантиметр", "LENGTH"),
                new ConversionUnit(0, "in", "Дюйм", "LENGTH"),

                new ConversionUnit(0, "kg", "Килограмм", "WEIGHT"),
                new ConversionUnit(0, "g", "Грамм", "WEIGHT"),
                new ConversionUnit(0, "t", "Тонна", "WEIGHT"),
                new ConversionUnit(0, "lb", "Фунт", "WEIGHT"),

                new ConversionUnit(0, "°C", "Градус Цельсия", "TEMPERATURE"),
                new ConversionUnit(0, "°F", "Градус Фаренгейта", "TEMPERATURE"),
                new ConversionUnit(0, "K", "Кельвин", "TEMPERATURE")
        );

        for (ConversionUnit unit : units) {
            if (unitRepository.findByCode(unit.code()).isEmpty()
                    && !unitRepository.save(unit)) {
                throw new IllegalStateException(
                        "Не удалось сохранить единицу: " + unit.code()
                );
            }
        }
    }

    private void initializeLengthRates() {
        Map<String, BigDecimal> factors = new LinkedHashMap<>();

        factors.put("m", bd("1"));
        factors.put("km", bd("1000"));
        factors.put("mi", bd("1609.344"));
        factors.put("cm", bd("0.01"));
        factors.put("in", bd("0.0254"));

        saveLinearRates(factors);
    }

    private void initializeWeightRates() {
        Map<String, BigDecimal> factors = new LinkedHashMap<>();

        factors.put("kg", bd("1"));
        factors.put("g", bd("0.001"));
        factors.put("t", bd("1000"));
        factors.put("lb", bd("0.45359237"));

        saveLinearRates(factors);
    }

    private void saveLinearRates(Map<String, BigDecimal> factors) {
        List<ConversionRate> rates = new ArrayList<>();

        for (var from : factors.entrySet()) {
            for (var to : factors.entrySet()) {
                BigDecimal multiplier = from.getValue()
                        .divide(to.getValue(), SCALE, ROUNDING);

                rates.add(new ConversionRate(
                        from.getKey(),
                        to.getKey(),
                        multiplier,
                        BigDecimal.ZERO
                ));
            }
        }

        saveRates(rates);
    }

    private void initializeTemperatureRates() {
        List<ConversionRate> rates = List.of(
                rate("°C", "°C", "1", "0"),
                rate("°C", "°F", "1.8", "32"),
                rate("°C", "K", "1", "273.15"),

                rate("°F", "°C", "0.5555555556", "-17.7777777778"),
                rate("°F", "°F", "1", "0"),
                rate("°F", "K", "0.5555555556", "255.3722222222"),

                rate("K", "°C", "1", "-273.15"),
                rate("K", "°F", "1.8", "-459.67"),
                rate("K", "K", "1", "0")
        );

        saveRates(rates);
    }

    private void initializeCurrencyRates() {
        Set<String> existingCurrencyCodes = rateRepository.findAll()
                .stream()
                .map(ConversionRate::fromCode)
                .filter(CURRENCY_CODES::contains)
                .collect(java.util.stream.Collectors.toSet());

        if (!existingCurrencyCodes.isEmpty()) {
            return;
        }

        Map<String, BigDecimal> rubRates = new LinkedHashMap<>();

        rubRates.put("RUB", bd("1"));
        rubRates.put("USD", bd("84.3414"));
        rubRates.put("EUR", bd("95.8709"));
        rubRates.put("CNY", bd("12.5355"));
        rubRates.put("KZT", bd("1.91"));

        List<ConversionRate> rates = new ArrayList<>();

        for (var from : rubRates.entrySet()) {
            for (var to : rubRates.entrySet()) {
                BigDecimal multiplier = from.getValue()
                        .divide(to.getValue(), SCALE, ROUNDING);

                rates.add(new ConversionRate(
                        from.getKey(),
                        to.getKey(),
                        multiplier,
                        BigDecimal.ZERO
                ));
            }
        }

        saveRates(rates);
    }

    private void saveRates(List<ConversionRate> rates) {
        if (!rateRepository.saveAll(rates)) {
            throw new IllegalStateException(
                    "Не удалось сохранить коэффициенты конвертации"
            );
        }
    }

    private ConversionRate rate(
            String from,
            String to,
            String multiplier,
            String offset
    ) {
        return new ConversionRate(
                from,
                to,
                bd(multiplier),
                bd(offset)
        );
    }

    private BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}
