package ru.urfu.converterbot.db.repository;

import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.db.DatabaseTestBase;
import ru.urfu.converterbot.service.models.ConversionHistory;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты репозитория истории конвертаций {@link ConversionHistoryRepositoryImpl}.
 */
class ConversionHistoryRepositoryImplTest extends DatabaseTestBase {

    /**
     * Проверяет сохранение записи истории.
     */
    @Test
    void saveReturnsTrue() {
        assertTrue(historyRepository.save(1L, "100 USD to EUR", "100 USD = 90 EUR"));
    }

    /**
     * Проверяет подсчёт количества записей пользователя.
     */
    @Test
    void countReturnsSavedEntries() {
        historyRepository.save(1L, "100 USD to EUR", "result1");
        historyRepository.save(1L, "50 EUR to USD", "result2");
        historyRepository.save(2L, "10 USD to RUB", "result3");

        assertEquals(2, historyRepository.count(1L));
        assertEquals(1, historyRepository.count(2L));
        assertEquals(0, historyRepository.count(3L));
    }

    /**
     * Проверяет постраничную выборку истории в обратном порядке.
     */
    @Test
    void findPageReturnsEntriesInDescendingOrder() {
        historyRepository.save(1L, "first", "result1");
        historyRepository.save(1L, "second", "result2");
        historyRepository.save(1L, "third", "result3");

        List<ConversionHistory> page = historyRepository.findPage(1L, 2, 0);

        assertEquals(2, page.size());
        assertEquals("third", page.get(0).input());
        assertEquals("second", page.get(1).input());
    }

    /**
     * Проверяет смещение при постраничной выборке.
     */
    @Test
    void findPageRespectsOffset() {
        historyRepository.save(1L, "first", "result1");
        historyRepository.save(1L, "second", "result2");
        historyRepository.save(1L, "third", "result3");

        List<ConversionHistory> page = historyRepository.findPage(1L, 2, 2);

        assertEquals(1, page.size());
        assertEquals("first", page.get(0).input());
    }

    /**
     * Проверяет удаление всей истории пользователя.
     */
    @Test
    void deleteAllRemovesUserHistory() {
        historyRepository.save(1L, "first", "result1");
        historyRepository.save(2L, "second", "result2");

        assertTrue(historyRepository.deleteAll(1L));
        assertEquals(0, historyRepository.count(1L));
        assertEquals(1, historyRepository.count(2L));
    }

    /**
     * Проверяет, что удаление пустой истории возвращает false.
     */
    @Test
    void deleteAllReturnsFalseWhenHistoryIsEmpty() {
        assertFalse(historyRepository.deleteAll(1L));
    }
}
