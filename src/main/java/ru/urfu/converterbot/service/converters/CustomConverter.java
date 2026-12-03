package ru.urfu.converterbot.service.converters;

import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.repository.CustomConversionRepository;
import ru.urfu.converterbot.service.exceptions.InvalidUserInputException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

 /**
 * Конвертер пользовательских (кастомных) единиц измерения.
 */
public class CustomConverter implements QuantityConverter {

    private final CustomConversionRepository conversionRepository;
    private final CurrencyConverter currencyConverter;

    /**
     * Создаёт конвертер кастомных единиц.
     *
     * @param conversionRepository репозиторий кастомных конверсий
     * @param currencyConverter конвертер стандартных валют
     */
    public CustomConverter(CustomConversionRepository conversionRepository,
                           CurrencyConverter currencyConverter) {
        this.conversionRepository = conversionRepository;
        this.currencyConverter = currencyConverter;
    }

    @Override
    public BigDecimal convert(BigDecimal value, ConversionUnit from, ConversionUnit to) {
        if (from.equals(to)) {
            return value;
        }

        if (from.isCustom() && to.isCustom()) {
            return convertCustomToCustom(value, from, to);
        }

        if (from.isCustom() && isCurrency(to)) {
            BigDecimal rate = findCustomToBaseRate(from);
            ConversionUnit base = currencyConverter.baseUnit();

            return currencyConverter.convert(value.multiply(rate), base, to);
        }

        if (isCurrency(from) && to.isCustom()) {
            BigDecimal rate = findCustomToBaseRate(to);
            ConversionUnit base = currencyConverter.baseUnit();

            BigDecimal valueInBase = currencyConverter.convert(value, from, base);
            return valueInBase.divide(rate, 4, RoundingMode.HALF_UP);
        }

        throw new InvalidUserInputException(from.name() + " to " + to.name(),
                "Кастомный конвертер поддерживает пользовательские единицы и валюты.");
    }

    private BigDecimal convertCustomToCustom(
            BigDecimal value,
            ConversionUnit from,
            ConversionUnit to
    ) {
        if (!from.chatId().equals(to.chatId())) {
            throw new InvalidUserInputException(from.name() + " to " + to.name(),
                    "Нельзя конвертировать единицы разных пользователей.");
        }

        long chatId = from.chatId();

        var conv = conversionRepository.findByChatIdFromAndAndTo(
                chatId, from.id(), to.id());
        if (conv.isPresent()) {
            return value.multiply(conv.get().rate()).setScale(4, RoundingMode.HALF_UP);
        }

        var reverse = conversionRepository.findByChatIdFromAndAndTo(
                chatId, to.id(), from.id());
        if (reverse.isPresent()) {
            return value.divide(reverse.get().rate(), 4, RoundingMode.HALF_UP);
        }

        throw new InvalidUserInputException(
                from.name() + " to " + to.name(),
                "Нет прямого курса между " + from.name() + " и " + to.name());
    }

    /**
     * Находит курс пользовательской валюты к базовой валюте (RUB).
     *
     * @param customUnit пользовательская единица
     * @return количество RUB за одну пользовательскую единицу
     */
    private BigDecimal findCustomToBaseRate(ConversionUnit customUnit) {
        long chatId = customUnit.chatId();
        long baseUnitId = currencyConverter.baseUnit().id();

        return conversionRepository.findAllOutgoing(chatId).stream()
                .filter(conversion ->
                        conversion.fromUnitId() == customUnit.id()
                                && conversion.toUnitId() == baseUnitId)
                .map(conversion -> conversion.rate())
                .findFirst()
                .orElseThrow(() -> new InvalidUserInputException(
                        customUnit.name(),
                        "Не задан курс пользовательской валюты к RUB."));
    }

    private boolean isCurrency(ConversionUnit unit) {
        return !unit.isCustom()
                && "CURRENCY".equalsIgnoreCase(unit.category());
    }

    @Override
    public Map<ConversionUnit, BigDecimal> getReferenceRates() {
        return new LinkedHashMap<>();
    }

    @Override
    public ConversionUnit baseUnit() {
        return null;
    }
}