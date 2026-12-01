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

    /**
     * Создаёт конвертер кастомных единиц.
     *
     * @param conversionRepository репозиторий кастомных конверсий
     */
    public CustomConverter(CustomConversionRepository conversionRepository) {
        this.conversionRepository = conversionRepository;
    }

    @Override
    public BigDecimal convert(BigDecimal value, ConversionUnit from, ConversionUnit to) {
        if (from.equals(to)) {
            return value;
        }

        if (!from.isCustom() || !to.isCustom()
                || !from.chatId().equals(to.chatId())) {
            throw new InvalidUserInputException(from.name() + " to " + to.name(),
                    "Кастомный конвертер поддерживает только кастомные единицы одного пользователя.");
        }

        long chatId = from.chatId();
        var conv = conversionRepository.findByChatIdFromAndAndTo(
                chatId, from.id(), to.id());
        if (conv.isPresent()) {
            return value.multiply(conv.get().rate())
                    .setScale(10, RoundingMode.HALF_UP);
        }
        var reverse = conversionRepository.findByChatIdFromAndAndTo(
                chatId, to.id(), from.id());
        if (reverse.isPresent()) {
            return value.divide(reverse.get().rate(), 10, RoundingMode.HALF_UP);
        }
        throw new InvalidUserInputException(
                from.name() + " to " + to.name(),
                "Нет прямого курса между " + from.name() + " и " + to.name());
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
