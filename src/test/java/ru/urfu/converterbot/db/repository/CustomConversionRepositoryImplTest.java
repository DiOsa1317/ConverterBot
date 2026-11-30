package ru.urfu.converterbot.db.repository;

import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.db.DatabaseTestBase;
import ru.urfu.converterbot.service.models.CustomConversion;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты репозитория пользовательских конверсий {@link CustomConversionRepositoryImpl}.
 */
class CustomConversionRepositoryImplTest extends DatabaseTestBase {

    /**
     * Проверяет сохранение новой пользовательской конверсии.
     */
    @Test
    void saveReturnsTrue() {
        var conversion = new CustomConversion("cookie", "calorie", new BigDecimal("300"), 1L);

        assertTrue(customRepository.save(conversion));
    }

    /**
     * Проверяет, что повторное сохранение той же конверсии возвращает false.
     */
    @Test
    void saveDuplicateReturnsFalse() {
        var conversion = new CustomConversion("cookie", "calorie", new BigDecimal("300"), 1L);

        assertTrue(customRepository.save(conversion));
        assertFalse(customRepository.save(conversion));
    }

    /**
     * Проверяет поиск пользовательской конверсии по чату и единицам.
     */
    @Test
    void findByChatIdFromAndToReturnsSavedConversion() {
        var conversion = new CustomConversion("cookie", "calorie", new BigDecimal("300"), 1L);
        customRepository.save(conversion);

        var found = customRepository.findByChatIdFromAndAndTo(1L, "cookie", "calorie");

        assertTrue(found.isPresent());
        assertEquals("cookie", found.get().fromUnit());
        assertEquals("calorie", found.get().toUnit());
        assertEquals(0, new BigDecimal("300").compareTo(found.get().rate()));
    }

    /**
     * Проверяет получение всех конверсий пользователя.
     */
    @Test
    void findAllOutgoingReturnsUserConversions() {
        customRepository.save(new CustomConversion("cookie", "calorie", new BigDecimal("300"), 1L));
        customRepository.save(new CustomConversion("step", "meter", new BigDecimal("0.75"), 2L));

        List<CustomConversion> conversions = customRepository.findAllOutgoing(1L);

        assertEquals(1, conversions.size());
        assertEquals("cookie", conversions.get(0).fromUnit());
    }

    /**
     * Проверяет удаление пользовательской конверсии.
     */
    @Test
    void deleteByChatIdAndFromAndToRemovesConversion() {
        customRepository.save(new CustomConversion("cookie", "calorie", new BigDecimal("300"), 1L));

        assertTrue(customRepository.deleteByChatIdAndFromAndTo(1L, "cookie", "calorie"));
        assertTrue(customRepository.findByChatIdFromAndAndTo(1L, "cookie", "calorie").isEmpty());
    }

    /**
     * Проверяет обновление курса пользовательской конверсии.
     */
    @Test
    void updateCustomConversionChangesRate() {
        customRepository.save(new CustomConversion("cookie", "calorie", new BigDecimal("300"), 1L));

        assertTrue(customRepository.updateCustomConversion(1L, "cookie", "calorie", new BigDecimal("350")));

        var updated = customRepository.findByChatIdFromAndAndTo(1L, "cookie", "calorie");
        assertTrue(updated.isPresent());
        assertEquals(0, new BigDecimal("350").compareTo(updated.get().rate()));
    }

    /**
     * Проверяет получение уникальных названий пользовательских единиц.
     */
    @Test
    void findAllUnitNamesReturnsDistinctNames() {
        customRepository.save(new CustomConversion("cookie", "calorie", new BigDecimal("300"), 1L));
        customRepository.save(new CustomConversion("cookie", "cup", new BigDecimal("2"), 1L));

        List<String> names = customRepository.findAllUnitNames(1L);

        assertEquals(3, names.size());
        assertTrue(names.contains("cookie"));
        assertTrue(names.contains("calorie"));
        assertTrue(names.contains("cup"));
    }
}
