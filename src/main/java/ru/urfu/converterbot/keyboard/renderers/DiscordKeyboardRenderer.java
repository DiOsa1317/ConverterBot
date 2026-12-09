package ru.urfu.converterbot.keyboard.renderers;

import net.dv8tion.jda.api.interactions.components.ActionRow;
import net.dv8tion.jda.api.interactions.components.buttons.Button;
import ru.urfu.converterbot.keyboard.models.KeyboardView;

import java.util.ArrayList;
import java.util.List;

/**
 * Конвертирует платформенно-независимую KeyboardView в компоненты Discord.
 */
public class DiscordKeyboardRenderer {

    /** Максимум кнопок в одной строке Discord. */
    private static final int MAX_BUTTONS_PER_ROW = 5;

    /** Максимум строк с компонентами в одном сообщении Discord. */
    private static final int MAX_ROWS = 5;

    /**
     * Преобразует представление клавиатуры в набор ActionRow для Discord.
     *
     * @param view описание клавиатуры
     * @return список строк с кнопками; пустой список, если клавиатура отсутствует
     */
    public List<ActionRow> render(KeyboardView view) {
        if (view == null || view.isEmpty()) {
            return List.of();
        }

        List<ActionRow> rows = new ArrayList<>();

        for (var row : view.rows()) {
            List<Button> buttons = new ArrayList<>();
            for (var button : row.buttons()) {
                buttons.add(Button.secondary(button.callbackData(), button.label()));
                if (buttons.size() == MAX_BUTTONS_PER_ROW) {
                    rows.add(ActionRow.of(buttons));
                    buttons = new ArrayList<>();
                    if (rows.size() == MAX_ROWS) {
                        return rows;
                    }
                }
            }
            if (!buttons.isEmpty()) {
                rows.add(ActionRow.of(buttons));
                if (rows.size() == MAX_ROWS) {
                    return rows;
                }
            }
        }

        return rows;
    }
}
