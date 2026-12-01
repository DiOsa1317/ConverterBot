package ru.urfu.converterbot.service.converters;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.repository.ConversionRateRepository;
import ru.urfu.converterbot.domain.repository.ConversionUnitRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Конвертер температуры.
 */
public class TemperatureConverter implements QuantityConverter {
    private static final String BASE_UNIT_CODE = "°C";
    private static final String CATEGORY = "TEMPERATURE";

    private final ConversionRateRepository rateRepository;
    private final ConversionUnitRepository unitRepository;

    /**
     * Создаёт конвертер, получая данные о соотношении температур
     */
    public TemperatureConverter(ConversionRateRepository rateRepository, ConversionUnitRepository unitRepository) {
        this.rateRepository = rateRepository;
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
                    "TemperatureConverter поддерживает только единицы температуры"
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

    @Override
    public ConversionUnit baseUnit() {
        return unitRepository.findByCode(BASE_UNIT_CODE)
                .orElseThrow(() -> new IllegalStateException(
                        "В БД не найдена базовая единица температуры: " + BASE_UNIT_CODE
                ));
    }
}
