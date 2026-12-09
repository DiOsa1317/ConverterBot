package ru.urfu.converterbot.keyboard.renderers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import net.dv8tion.jda.api.interactions.components.buttons.Button;

import ru.urfu.converterbot.keyboard.KeyboardFactory;
import ru.urfu.converterbot.keyboard.models.ButtonAction;
import ru.urfu.converterbot.keyboard.models.KeyboardButton;
import ru.urfu.converterbot.keyboard.models.KeyboardRow;
import ru.urfu.converterbot.keyboard.models.KeyboardView;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionUnitRepository;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты рендерера клавиатур {@link DiscordKeyboardRenderer}.
 */
class DiscordKeyboardRendererTest {

    /** Рендерер, используемый во всех тестах. */
    private final DiscordKeyboardRenderer renderer = new DiscordKeyboardRenderer();

    /** Фабрика клавиатур для подготовки данных. */
    private final KeyboardFactory factory = new KeyboardFactory(new FakeConversionUnitRepository());

    /**
     * Проверяет возврат пустого списка для null и пустой клавиатуры.
     */
    @Test
    @DisplayName("null и пустая клавиатура -> пустой список")
    void nullOrEmpty() {
        assertTrue(renderer.render(null).isEmpty());
        assertTrue(renderer.render(new KeyboardView(null)).isEmpty());
        assertTrue(renderer.render(new KeyboardView(List.of())).isEmpty());
    }

    /**
     * Проверяет, что каждая строка клавиатуры превращается в ActionRow.
     */
    @Test
    @DisplayName("Главное меню -> ActionRow на каждую строку")
    void rendersMainMenu() {
        var rows = renderer.render(factory.createMainMenu());
        assertEquals(3, rows.size());
        assertEquals(2, rows.get(0).getComponents().size());
    }

    /**
     * Проверяет, что callback-данные кнопки используются как id компонента.
     */
    @Test
    @DisplayName("callback-данные сохраняются в id кнопки")
    void reusesCallbackData() {
        var view = new KeyboardView(List.of(
                new KeyboardRow(List.of(
                        new KeyboardButton("Валюты", ButtonAction.TYPE, "CURRENCY")))));
        var rows = renderer.render(view);
        var button = (Button) rows.get(0).getComponents().get(0);
        assertEquals("TYPE:CURRENCY", button.getId());
        assertEquals("Валюты", button.getLabel());
    }

    /**
     * Проверяет разбиение длинной строки с превышением лимита Discord.
     */
    @Test
    @DisplayName("Не более 5 кнопок в одной строке")
    void splitsLongRow() {
        var buttons = new ArrayList<KeyboardButton>();
        for (int i = 0; i < 7; i++) {
            buttons.add(new KeyboardButton("b" + i, ButtonAction.FROM, "U" + i));
        }
        var rows = renderer.render(new KeyboardView(List.of(new KeyboardRow(buttons))));
        assertEquals(2, rows.size());
        assertEquals(5, rows.get(0).getComponents().size());
        assertEquals(2, rows.get(1).getComponents().size());
    }

    /**
     * Проверяет ограничение на количество строк с компонентами.
     */
    @Test
    @DisplayName("Не более 5 строк с компонентами")
    void limitsRows() {
        var keyboardRows = new ArrayList<KeyboardRow>();
        for (int i = 0; i < 10; i++) {
            keyboardRows.add(new KeyboardRow(List.of(
                    new KeyboardButton("b" + i, ButtonAction.FROM, "U" + i))));
        }
        var rows = renderer.render(new KeyboardView(keyboardRows));
        assertEquals(5, rows.size());
    }
}
