package ru.urfu.converterbot.keyboard;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.keyboard.models.*;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionUnitRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты фабрики клавиатур {@link KeyboardFactory}.
 */
class KeyboardFactoryTest {
    /** Фабрика клавиатур, используемая во всех тестах. */
    private final KeyboardFactory factory;

    public KeyboardFactoryTest() {
        // Заполняем справочник единицами длины
        var unitRepository = new FakeConversionUnitRepository();
        unitRepository.save(new ru.urfu.converterbot.domain.models.ConversionUnit(
            0L, null, "m", "Метр", "LENGTH", List.of("METER", "meter", "м", "метр")));
        unitRepository.save(new ru.urfu.converterbot.domain.models.ConversionUnit(
            0L, null, "km", "Километр", "LENGTH", List.of("KILOMETER", "километр", "км")));
        unitRepository.save(new ru.urfu.converterbot.domain.models.ConversionUnit(
            0L, null, "mi", "Миля", "LENGTH", List.of("MILE", "ми", "миля")));
        unitRepository.save(new ru.urfu.converterbot.domain.models.ConversionUnit(
            0L, null, "cm", "Сантиметр", "LENGTH", List.of("CENTIMETER", "CM", "см", "сантиметр")));
        unitRepository.save(new ru.urfu.converterbot.domain.models.ConversionUnit(
            0L, null, "in", "Дюйм", "LENGTH", List.of("INCH", "IN", "дюйм")));
        factory = new KeyboardFactory(unitRepository);
    }

    /**
     * Проверяет состав главного меню.
     */
    @Test
    @DisplayName("Главное меню: 4 категории + мои конверсии, без кнопки 'Меню'")
    void mainMenu() {
        var view = factory.createMainMenu();
        assertFalse(view.isEmpty());
        assertEquals(3, view.rows().size());
        var labels = view.rows().stream().flatMap(r -> r.buttons().stream())
                .map(KeyboardButton::label).toList();
        assertEquals(List.of("Валюты", "Температура", "Вес", "Длина", "Мои конверсии", "История"), labels);
    }

    /**
     * Проверяет клавиатуру выбора исходной единицы.
     */
    @Test
    @DisplayName("Клавиатура исходной единицы содержит все единицы и кнопку 'Меню'")
    void sourceKeyboard() {
        var view = factory.createSourceUnitKeyboard("LENGTH", 1L);
        var labels = view.rows().stream().flatMap(r -> r.buttons().stream())
                .map(KeyboardButton::label).toList();
        assertEquals(List.of("m", "km", "mi", "cm", "in", "В главное меню"), labels);
    }

    /**
     * Проверяет исключение исходной единицы из целевой клавиатуры.
     */
    @Test
    @DisplayName("Клавиатура целевой единицы исключает исходную")
    void targetKeyboard() {
        var view = factory.createTargetUnitKeyboard("LENGTH", "km", 1L);
        var labels = view.rows().stream().flatMap(r -> r.buttons().stream())
                .map(KeyboardButton::label).toList();
        assertEquals(List.of("m", "mi", "cm", "in", "В главное меню"), labels);
    }

    /**
     * Проверяет выбор клавиатуры по состоянию диалога.
     */
    @Test
    @DisplayName("createFor возвращает клавиатуру для каждого состояния")
    void createFor() {
        assertNotNull(factory.createFor(new ChatContext(State.IDLE, null, null, null, null), 1L));
        assertNotNull(factory.createFor(new ChatContext(State.AWAITING_SOURCE, "LENGTH", null, null, null), 1L));
        assertNotNull(factory.createFor(new ChatContext(State.AWAITING_TARGET, "LENGTH", "10", "m", null), 1L));
    }

    /**
     * Проверяет получение единиц по категории.
     */
    @Test
    @DisplayName("unitsOf: известная категория / неизвестная")
    void unitsOf() {
        assertEquals(5, factory.unitsOf("LENGTH", 1L).size());
        assertTrue(factory.unitsOf("UNKNOWN", 1L).isEmpty());
    }
}
