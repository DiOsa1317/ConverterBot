package ru.urfu.converterbot.service.converters;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.repository.ConversionRateRepository;
import ru.urfu.converterbot.domain.repository.ConversionUnitRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Конвертер валют для обработки запросов на конвертацию.
 */
public class CurrencyConverter implements QuantityConverter {
    private static final String BASE_UNIT_CODE = "RUB";
    private static final String CATEGORY = "CURRENCY";

    private final ConversionRateRepository rateRepository;
    private final ConversionUnitRepository unitRepository;

    private final Supplier<LocalDateTime> lastUpdatedSupplier;

    /**
     * Создаёт конвертер, получая данные о соотношении валют
     */
    public CurrencyConverter(ConversionRateRepository rateRepository,
        Supplier<LocalDateTime> lastUpdatedSupplier,
        ConversionUnitRepository unitRepository) {
        this.rateRepository = rateRepository;
        this.lastUpdatedSupplier = lastUpdatedSupplier;
        this.unitRepository = unitRepository;
    }

    @Override
    public BigDecimal convert(BigDecimal value, ConversionUnit from, ConversionUnit to) {
        if (from.equals(to)) {
            return value;
        }

        if (!CATEGORY.equalsIgnoreCase(from.category())
                || !CATEGORY.equalsIgnoreCase(to.category())) {
            throw new IllegalArgumentException(
                    "CurrencyConverter поддерживает только валюты"
            );
        }

        ConversionRate rate = rateRepository.findByCodes(from.code(), to.code())
                .orElseThrow(() -> new IllegalStateException(
                        "Не найден коэффициент конвертации: "
                                + from.code() + " -> " + to.code()));
        return value.multiply(rate.multiplier())
                .add(rate.offsetValue())
                .setScale(10, RoundingMode.HALF_UP);
    }

    @Override
    public Map<ConversionUnit, BigDecimal> getReferenceRates() {
        ConversionUnit base = baseUnit();
        Map<ConversionUnit, BigDecimal> rates = new LinkedHashMap<>();
        for (ConversionUnit unit : unitRepository.findAll()) {
            if (CATEGORY.equalsIgnoreCase(unit.category())
                    && !unit.equals(base)) {
                rates.put(unit, convert(BigDecimal.ONE, base, unit));
            }
        }
        return rates;
    }

    /**
     * Возвращает время последнего обновления курсов.
     *
     * @return время последнего обновления или {@code null}, если обновления ещё не было
     */
    public LocalDateTime lastUpdated() {
        return lastUpdatedSupplier.get();
    }

    @Override
    public ConversionUnit baseUnit() {
        return unitRepository.findByCode(BASE_UNIT_CODE)
                .orElseThrow(() -> new IllegalStateException(
                        "В БД не найдена базовая единица валюты: " + BASE_UNIT_CODE
                ));
    }
}
