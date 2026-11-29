package ru.urfu.converterbot.service.converters;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.domain.repository.ConversionRateRepository;
import ru.urfu.converterbot.service.models.CurrencyType;
import ru.urfu.converterbot.service.models.QuantityType;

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

    private final ConversionRateRepository rateRepository;

    private final Supplier<LocalDateTime> lastUpdatedSupplier;

    /**
     * Создаёт конвертер, получая данные о соотношении валют
     */
    public CurrencyConverter(ConversionRateRepository rateRepository,
        Supplier<LocalDateTime> lastUpdatedSupplier) {
        this.rateRepository = rateRepository;
        this.lastUpdatedSupplier = lastUpdatedSupplier;
    }

    @Override
    public BigDecimal convert(BigDecimal value, QuantityType from, QuantityType to) {
        if (from == to) {
            return value;
        }

        ConversionRate rate = rateRepository.findByCodes(from.getCode(), to.getCode())
                .orElseThrow(() -> new IllegalStateException(
                        "Не найден коэффициент конвертации: "
                                + from.getCode() + " -> " + to.getCode()));

        return value.multiply(rate.multiplier())
                .add(rate.offsetValue())
                .setScale(10, RoundingMode.HALF_UP);
    }

    @Override
    public Map<QuantityType, BigDecimal> getReferenceRates() {
        var rates = new LinkedHashMap<QuantityType, BigDecimal>();
        for (CurrencyType unit : CurrencyType.values()) {
            if (unit != CurrencyType.RUB) {
                rates.put(unit, convert(BigDecimal.ONE, CurrencyType.RUB, unit));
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
    public QuantityType baseUnit() {
        return CurrencyType.RUB;
    }
}
