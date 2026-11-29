package ru.urfu.converterbot.service;

import org.jetbrains.annotations.NotNull;
import ru.urfu.converterbot.domain.repository.CustomConversionRepository;
import ru.urfu.converterbot.service.exceptions.InvalidUserInputException;
import ru.urfu.converterbot.service.models.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Парсер входных сообщений клиента для извлечения единиц измерения.
 */
public class ClientInputParser implements Parser {

    private final CustomConversionRepository customConversionRepository;

    /** Слово-разделитель между единицами измерения. */
    private static final String TO_SEPARATOR = "to";

    public ClientInputParser(CustomConversionRepository customConversionRepository) {
        this.customConversionRepository = customConversionRepository;
    }

    /**
     * Разбирает сообщение формата «число единица to единица».
     *
     * @param message сообщение пользователя
     * @param chatId идентификатор чата
     * @return запрос на конвертацию
     * @throws InvalidUserInputException если сообщение имеет неверный формат
     */
    @Override
    public ConversionRequest parse(@NotNull String message, long chatId)
            throws InvalidUserInputException {

        Objects.requireNonNull(message, "Сообщение не может быть null");

        String[] parts = message.trim().split("\\s+");

        if (parts.length != 4 || !parts[2].equalsIgnoreCase(TO_SEPARATOR)) {
            throw new InvalidUserInputException(message,
                    "Сообщение должно выглядеть как «[число] [единица 1] to [единица 2]»");
        }

        var value = parseValue(message, parts[0]);

        var customUnitNames = customConversionRepository.findAllUnitNames(chatId);

        var from = parseUnit(message, parts[1], chatId, customUnitNames);
        var to = parseUnit(message, parts[3], chatId, customUnitNames);

        return new ConversionRequest(value, from, to);
    }

    /**
     * Преобразует текстовый токен в число.
     *
     * @param originalMessage исходное сообщение
     * @param token числовой токен
     * @return числовое значение
     * @throws InvalidUserInputException если токен не является числом
     */
    private BigDecimal parseValue(String originalMessage, String token)
            throws InvalidUserInputException {
        try {
            return new BigDecimal(token);
        } catch (NumberFormatException exception) {
            throw new InvalidUserInputException(
                    originalMessage,
                    "Первое слово должно быть числом. Например: 100 USD to EUR"
            );
        }
    }

    /**
     * Распознаёт стандартную или пользовательскую единицу измерения.
     *
     * @param originalMessage исходное сообщение
     * @param token код единицы измерения
     * @param chatId идентификатор чата
     * @param customUnitNames названия пользовательских единиц
     * @return распознанная единица измерения
     * @throws InvalidUserInputException если единица не найдена
     */
    private QuantityType parseUnit(
            String originalMessage,
            String token,
            long chatId,
            List<String> customUnitNames
    ) throws InvalidUserInputException {

        Optional<QuantityType> standard = findStandardUnit(token);

        if (standard.isPresent()) {
            return standard.get();
        }

        if (customUnitNames.contains(token)) {
            return new CustomQuantityType(token, chatId);
        }

        throw new InvalidUserInputException(
                originalMessage,
                "Неизвестная единица измерения: " + token
        );
    }

    /**
     * Ищет единицу среди стандартных категорий.
     *
     * @param code код или альтернативное название единицы
     * @return найденная единица или пустой Optional
     */
    private Optional<QuantityType> findStandardUnit(String code) {
        return QuantityType.fromCode(CurrencyType.class, code)
                .map(unit -> (QuantityType) unit)
                .or(() -> QuantityType.fromCode(LengthType.class, code).map(unit -> (QuantityType) unit))
                .or(() -> QuantityType.fromCode(WeightType.class, code).map(unit -> (QuantityType) unit))
                .or(() -> QuantityType.fromCode(TemperatureType.class, code).map(unit -> (QuantityType) unit));
    }
}