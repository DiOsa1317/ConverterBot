package ru.urfu.converterbot.service;

import java.time.temporal.TemporalAccessor;
import java.util.List;

import ru.urfu.converterbot.domain.repository.ConversionHistoryRepository;

/**
 * Сервис для работы с данными истории конвертации
 */
public class HistoryDataService {
    private final ConversionHistoryRepository historyRepository;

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
    public HistoryDataService(ConversionHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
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
