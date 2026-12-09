package ru.urfu.converterbot.db.repository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.db.DatabaseConfig;
import ru.urfu.converterbot.db.DatabaseInitializer;
import ru.urfu.converterbot.db.SqlExecutor;
import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.models.CustomConversion;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты репозитория пользовательских конверсий {@link CustomConversionRepositoryImpl}.
 */
class CustomConversionRepositoryImplTest {

    private CustomConversionRepositoryImpl customRepository;
    private ConversionUnitRepositoryImpl unitRepository;
    private DatabaseConfig db;
    private SqlExecutor sqlExecutor;

    @BeforeEach
    void setUp() throws SQLException {
        var props = new Properties();
        props.setProperty("db.url", "jdbc:h2:mem:test_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        props.setProperty("db.user", "sa");
        db = new DatabaseConfig("config/database.properties", props);
        sqlExecutor = new SqlExecutor(db);
        new DatabaseInitializer(sqlExecutor).initSchema();
        unitRepository = new ConversionUnitRepositoryImpl(sqlExecutor);
        customRepository = new CustomConversionRepositoryImpl(sqlExecutor);

        unitRepository.save(new ConversionUnit(0L, 1L, "c1_cookie", "cookie", "CUSTOM", List.of()));
        unitRepository.save(new ConversionUnit(0L, 1L, "c1_calorie", "calorie", "CUSTOM", List.of()));
    }

    @AfterEach
    void tearDown() {
        sqlExecutor.close();
    }

    /**
     * Проверяет сохранение новой пользовательской конверсии.
     */
    @Test
    void saveReturnsTrue() {
        var fromId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_cookie"))
                .findFirst()
                .orElseThrow().id();
        var toId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_calorie"))
                .findFirst()
                .orElseThrow().id();

        var conversion = new CustomConversion(fromId, toId, new BigDecimal("300"), 1L);

        assertTrue(customRepository.save(conversion));
    }

    /**
     * Проверяет, что повторное сохранение той же конверсии возвращает false.
     */
    @Test
    void saveDuplicateReturnsFalse() {
        var fromId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_cookie"))
                .findFirst()
                .orElseThrow().id();
        var toId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_calorie"))
                .findFirst()
                .orElseThrow().id();

        var conversion = new CustomConversion(fromId, toId, new BigDecimal("300"), 1L);

        assertTrue(customRepository.save(conversion));
        assertFalse(customRepository.save(conversion));
    }

    /**
     * Проверяет поиск пользовательской конверсии по чату и единицам.
     */
    @Test
    void findByChatIdFromAndToReturnsSavedConversion() {
        var fromId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_cookie"))
                .findFirst()
                .orElseThrow().id();
        var toId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_calorie"))
                .findFirst()
                .orElseThrow().id();

        var conversion = new CustomConversion(fromId, toId, new BigDecimal("300"), 1L);
        customRepository.save(conversion);

        var found = customRepository.findByChatIdFromAndAndTo(1L, fromId, toId);

        assertTrue(found.isPresent());
        assertEquals(fromId, found.get().fromUnitId());
        assertEquals(toId, found.get().toUnitId());
        assertEquals(0, new BigDecimal("300").compareTo(found.get().rate()));
    }

    /**
     * Проверяет получение всех конверсий пользователя.
     */
    @Test
    void findAllOutgoingReturnsUserConversions() {
        var fromId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_cookie"))
                .findFirst()
                .orElseThrow().id();
        var toId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_calorie"))
                .findFirst()
                .orElseThrow().id();

        customRepository.save(new CustomConversion(fromId, toId, new BigDecimal("300"), 1L));
        customRepository.save(new CustomConversion(toId, fromId, new BigDecimal("0.75"), 2L));

        List<CustomConversion> conversions = customRepository.findAllOutgoing(1L);

        assertEquals(1, conversions.size());
        assertEquals(fromId, conversions.get(0).fromUnitId());
    }

    /**
     * Проверяет удаление пользовательской конверсии.
     */
    @Test
    void deleteByChatIdAndFromAndToRemovesConversion() {
        var fromId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_cookie"))
                .findFirst()
                .orElseThrow().id();
        var toId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_calorie"))
                .findFirst()
                .orElseThrow().id();

        customRepository.save(new CustomConversion(fromId, toId, new BigDecimal("300"), 1L));

        assertTrue(customRepository.deleteByChatIdAndFromAndTo(1L, fromId, toId));
        assertTrue(customRepository.findByChatIdFromAndAndTo(1L, fromId, toId).isEmpty());
    }

    /**
     * Проверяет обновление курса пользовательской конверсии.
     */
    @Test
    void updateCustomConversionChangesRate() {
        var fromId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_cookie"))
                .findFirst()
                .orElseThrow().id();
        var toId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_calorie"))
                .findFirst()
                .orElseThrow().id();

        customRepository.save(new CustomConversion(fromId, toId, new BigDecimal("300"), 1L));

        assertTrue(customRepository.updateCustomConversion(1L, fromId, toId, new BigDecimal("350")));

        var updated = customRepository.findByChatIdFromAndAndTo(1L, fromId, toId);
        assertTrue(updated.isPresent());
        assertEquals(0, new BigDecimal("350").compareTo(updated.get().rate()));
    }

    /**
     * Проверяет получение уникальных названий пользовательских единиц.
     */
    @Test
    void findAllUnitNamesReturnsDistinctNames() {
        unitRepository.save(new ConversionUnit(0L, 1L, "c1_cup", "cup", "CUSTOM", List.of()));
        var cookieId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_cookie"))
                .findFirst()
                .orElseThrow().id();
        var calorieId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_calorie"))
                .findFirst()
                .orElseThrow().id();
        var cupId = unitRepository.findAll().stream()
                .filter(u -> u.code().equals("c1_cup"))
                .findFirst()
                .orElseThrow().id();

        customRepository.save(new CustomConversion(cookieId, calorieId, new BigDecimal("300"), 1L));
        customRepository.save(new CustomConversion(cookieId, cupId, new BigDecimal("2"), 1L));

        List<String> names = customRepository.findAllUnitNames(1L);

        assertEquals(3, names.size());
        assertTrue(names.contains("cookie"));
        assertTrue(names.contains("calorie"));
        assertTrue(names.contains("cup"));
    }
}
