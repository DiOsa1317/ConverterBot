package ru.urfu.converterbot.service.converters;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.domain.repository.ConversionRateRepository;
import ru.urfu.converterbot.service.models.LengthType;
import ru.urfu.converterbot.service.models.QuantityType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Конвертер длины.
 */
public class LengthConverter implements QuantityConverter {

    private final ConversionRateRepository rateRepository;

    /**
     * Создаёт конвертер с репозиторием коэффициентов.
     */
    public LengthConverter(ConversionRateRepository rateRepository) {
        this.rateRepository = rateRepository;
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
        for (LengthType unit : LengthType.values()) {
            if (unit != LengthType.METER) {
                rates.put(unit, convert(BigDecimal.ONE, LengthType.METER, unit));
            }
        }
        return rates;
    }

    @Override
    public QuantityType baseUnit() {
        return LengthType.METER;
    }
}
