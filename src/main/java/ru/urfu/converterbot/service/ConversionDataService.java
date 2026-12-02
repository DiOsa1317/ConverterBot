package ru.urfu.converterbot.service;

import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.models.CustomConversion;
import ru.urfu.converterbot.domain.repository.ConversionHistoryRepository;
import ru.urfu.converterbot.domain.repository.CustomConversionRepository;
import ru.urfu.converterbot.domain.repository.ConversionUnitRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.time.temporal.TemporalAccessor;

/**
 * Сервис для работы с данными конвертации:
 * пользовательскими конверсиями, единицами измерения и историей.
 */
public class ConversionDataService {

    private final CustomConversionRepository customConversionRepository;
    private final ConversionHistoryRepository historyRepository;
    private final ConversionUnitRepository unitRepository;

    /**
     * Запись истории конвертаций.
     *
     * @param input исходный запрос
     * @param result результат конвертации
     * @param createdAt дата и время создания записи
     */
    public record HistoryItem(String input, String result, TemporalAccessor createdAt) {
    }
    
    /**
     * Создаёт сервис для работы с данными конвертации.
     *
     * @param customConversionRepository репозиторий пользовательских конверсий
     * @param historyRepository репозиторий истории конвертаций
     * @param unitRepository репозиторий единиц измерения
     */
    public ConversionDataService(CustomConversionRepository customConversionRepository,
                                 ConversionHistoryRepository historyRepository,
                                 ConversionUnitRepository unitRepository) {
        this.customConversionRepository = customConversionRepository;
        this.historyRepository = historyRepository;
        this.unitRepository = unitRepository;
    }

    /**
     * Сохраняет пользовательскую конверсию.
     *
     * @param conversion данные пользовательской конверсии
     * @return true, если конверсия успешно сохранена
     */
    public boolean saveCustomConversion(CustomConversion conversion) {
        return customConversionRepository.save(conversion);
    }

    /**
     * Находит пользовательскую конверсию по чату и идентификаторам единиц.
     *
     * @param chatId идентификатор чата
     * @param fromId идентификатор исходной единицы
     * @param toId идентификатор целевой единицы
     * @return найденная конверсия или Optional.empty(), если она отсутствует
     */
    public Optional<CustomConversion> findCustomConversion(long chatId, long fromId, long toId) {
        return customConversionRepository.findByChatIdFromAndAndTo(chatId, fromId, toId);
    }

    /**
     * Возвращает все исходящие пользовательские конверсии чата.
     *
     * @param chatId идентификатор чата
     * @return список пользовательских конверсий
     */
    public List<CustomConversion> findAllOutgoing(long chatId) {
        return customConversionRepository.findAllOutgoing(chatId);
    }

    /**
     * Обновляет курс пользовательской конверсии.
     *
     * @param chatId идентификатор чата
     * @param fromId идентификатор исходной единицы
     * @param toId идентификатор целевой единицы
     * @param rate новый курс конверсии
     * @return true, если курс успешно обновлён
     */
    public boolean updateCustomConversion(long chatId, long fromId, long toId, BigDecimal rate) {
        return customConversionRepository.updateCustomConversion(chatId, fromId, toId, rate);
    }

    /**
     * Удаляет пользовательскую конверсию.
     *
     * @param chatId идентификатор чата
     * @param fromId идентификатор исходной единицы
     * @param toId идентификатор целевой единицы
     * @return true, если конверсия успешно удалена
     */
    public boolean deleteCustomConversion(long chatId, long fromId, long toId) {
        return customConversionRepository.deleteByChatIdAndFromAndTo(chatId, fromId, toId);
    }

    /**
     * Возвращает все единицы измерения, доступные чату.
     *
     * @param chatId идентификатор чата
     * @return список доступных единиц измерения
     */
    public List<ConversionUnit> findAllAvailableUnits(long chatId) {
        return unitRepository.findAllAvailableToChat(chatId);
    }

    /**
     * Находит единицу измерения по её идентификатору среди доступных чату.
     *
     * @param chatId идентификатор чата
     * @param unitId идентификатор единицы измерения
     * @return найденная единица или Optional.empty(), если она отсутствует
     */
    public Optional<ConversionUnit> findUnitById(long chatId, long unitId) {
        return unitRepository.findAllAvailableToChat(chatId).stream()
                .filter(unit -> unit.id() == unitId)
                .findFirst();
    }

    /**
     * Находит единицу измерения по названию или создаёт новую пользовательскую единицу.
     *
     * @param chatId идентификатор чата
     * @param name название единицы измерения
     * @return найденная или созданная единица, если она доступна
     */
    public Optional<ConversionUnit> findOrCreateUnit(long chatId, String name) {
        var availableUnits = unitRepository.findAllAvailableToChat(chatId);

        var existing = availableUnits.stream()
                .filter(unit -> unit.code().equalsIgnoreCase(name)
                        || unit.name().equalsIgnoreCase(name)
                        || unit.aliases().stream().anyMatch(alias -> alias.equalsIgnoreCase(name)))
                .findFirst();

        if (existing.isPresent()) {
            return existing;
        }

        var code = "c" + Long.toUnsignedString(chatId, 36) + "_" + name.toLowerCase();

        var unit = new ConversionUnit(
                0L,
                chatId,
                code,
                name,
                "CUSTOM",
                List.of()
        );

        if (!unitRepository.save(unit)) {
            return unitRepository.findByCodeAndChatId(code, chatId);
        }

        return unitRepository.findByCodeAndChatId(code, chatId);
    }

    /**
     * Проверяет, существует ли доступная чату единица измерения с указанным названием или кодом.
     *
     * @param chatId идентификатор чата
     * @param name название или код единицы измерения
     * @return true, если единица измерения найдена
     */
    public boolean unitExists(long chatId, String name) {
        return unitRepository.findAllAvailableToChat(chatId).stream()
                .anyMatch(unit -> unit.code().equalsIgnoreCase(name)
                        || unit.name().equalsIgnoreCase(name)
                        || unit.aliases().stream().anyMatch(alias -> alias.equalsIgnoreCase(name)));
    }

    /**
     * Сохраняет запись в истории конвертаций.
     *
     * @param chatId идентификатор чата
     * @param input исходный запрос
     * @param result результат конвертации
     */
    public void saveHistory(long chatId, String input, String result) {
        historyRepository.save(chatId, input, result);
    }

    /**
     * Возвращает количество записей в истории конвертаций чата.
     *
     * @param chatId идентификатор чата
     * @return количество записей
     */
    public int countHistory(long chatId) {
        return historyRepository.count(chatId);
    }

    /**
     * Возвращает страницу истории конвертаций.
     *
     * @param chatId идентификатор чата
     * @param limit максимальное количество записей на странице
     * @param offset смещение от начала списка записей
     * @return список записей истории
     */
    public List<HistoryItem> findHistoryPage(long chatId, int limit, int offset) {
        return historyRepository.findPage(chatId, limit, offset).stream()
                .map(entry -> new HistoryItem(entry.input(), entry.result(), entry.createdAt()))
                .toList();
    }

    /**
     * Удаляет всю историю конвертаций чата.
     *
     * @param chatId идентификатор чата
     */
    public void deleteHistory(long chatId) {
        historyRepository.deleteAll(chatId);
    }
}