package ru.urfu.converterbot.keyboard;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.models.CustomConversion;
import ru.urfu.converterbot.domain.repository.ConversionUnitRepository;
import ru.urfu.converterbot.keyboard.models.ButtonAction;
import ru.urfu.converterbot.keyboard.models.ChatContext;
import ru.urfu.converterbot.keyboard.models.KeyboardButton;
import ru.urfu.converterbot.keyboard.models.KeyboardRow;
import ru.urfu.converterbot.keyboard.models.KeyboardView;

import java.util.ArrayList;
import java.util.List;

/** Класс для создания клавиатур */
public class KeyboardFactory {
    
    private final ConversionUnitRepository unitRepository;

    public KeyboardFactory(ConversionUnitRepository unitRepository) {
        this.unitRepository = unitRepository;
    }
    /**
     * Создаёт главное меню с категориями конвертации.
     *
     * @return клавиатура главного меню
     */
    @NotNull
    public KeyboardView createMainMenu() {
        return toView(List.of(
                new KeyboardButton("Валюты", ButtonAction.TYPE, "CURRENCY"),
                new KeyboardButton("Температура", ButtonAction.TYPE, "TEMPERATURE"),
                new KeyboardButton("Вес", ButtonAction.TYPE, "WEIGHT"),
                new KeyboardButton("Длина", ButtonAction.TYPE, "LENGTH"),
                new KeyboardButton("Мои конверсии", ButtonAction.CUSTOM_CONVERSIONS, ""),
                new KeyboardButton("История", ButtonAction.HISTORY, "")
        ), true);
    }

    /**
     * Создаёт клавиатуру выбора исходной единицы измерения.
     *
     * @param conversionType категория конвертации
     * @return клавиатура выбора исходной единицы и кнопка меню
     */
    @NotNull
    public KeyboardView createSourceUnitKeyboard(@NotNull String conversionType, long chatId) {
        var buttons = new ArrayList<KeyboardButton>();
        for (ConversionUnit unit : unitsOf(conversionType, chatId)) {
            buttons.add(new KeyboardButton(getUnitDisplayName(unit), ButtonAction.FROM, unit.code()));
        }
        return toView(buttons, false);
    }

    /**
     * Создаёт клавиатуру выбора целевой единицы измерения.
     *
     * <p>Исходная единица исключается из списка вариантов.</p>
     *
     * @param conversionType категория конвертации
     * @param fromUnit код исходной единицы
     * @return клавиатура выбора целевой единицы и кнопка меню
     */
    @NotNull
    public KeyboardView createTargetUnitKeyboard(
                @NotNull String conversionType, 
                @NotNull String fromUnit,
                long chatId) {
        var buttons = new ArrayList<KeyboardButton>();
        for (ConversionUnit unit : unitsOf(conversionType, chatId)) {
            if (!unit.code().equalsIgnoreCase(fromUnit)) {
                buttons.add(new KeyboardButton(
                        getUnitDisplayName(unit),
                        ButtonAction.TO,
                        unit.code()
                ));
            }
        }
        return toView(buttons, false);
    }

    /** Создает меню для работы с кастомными переводами*/
    @NotNull
    public KeyboardView createCustomConversionMenu() {
        return toView(List.of(
                new KeyboardButton("Добавить конверсию", ButtonAction.ADD_CUSTOM_CONV, ""),
                new KeyboardButton("Мои конверсии", ButtonAction.LIST_CUSTOM_CONV, ""),
                new KeyboardButton("Обновить конверсию", ButtonAction.UPDATE_CUSTOM, ""),
                new KeyboardButton("Удалить конверсию", ButtonAction.DELETE_CUSTOM, "")
                ), false);
    }

    /**
     * Создаёт клавиатуру для страницы истории.
     *
     * @param currentPage текущая страница, начиная с 0
     * @param totalPages общее количество страниц
     */
    @NotNull
    public KeyboardView createHistoryKeyboard(int currentPage, int totalPages) {
        var rows = new ArrayList<KeyboardRow>();
        var navigationButtons = new ArrayList<KeyboardButton>();

        if (currentPage > 0) {
            navigationButtons.add(new KeyboardButton(
                    "Назад", ButtonAction.HISTORY_PAGE,
                    String.valueOf(currentPage - 1)
            ));
        }
        if (currentPage < totalPages - 1) {
            navigationButtons.add(new KeyboardButton(
                    "Вперёд", ButtonAction.HISTORY_PAGE,
                    String.valueOf(currentPage + 1)
            ));
        }
        if (!navigationButtons.isEmpty()) {
            rows.add(new KeyboardRow(navigationButtons));
        }

        rows.add(new KeyboardRow(List.of(
                new KeyboardButton("Очистить историю", ButtonAction.HISTORY_CLEAR, "")
        )));
        rows.add(new KeyboardRow(List.of(
                new KeyboardButton("В главное меню", ButtonAction.MENU, "")
        )));
        return new KeyboardView(rows);
    }

    /** Создает клавиатуру из кастомных конверсий пользователей (
     * @param conversions )*/
    @NotNull
    public KeyboardView createCustomConversionList(long chatId, List<CustomConversion> conversions) {
        var buttons = new ArrayList<KeyboardButton>();
        for (var conversion : conversions) {
            var from = findUnitName(chatId, conversion.fromUnitId());
            var to = findUnitName(chatId, conversion.toUnitId());
            buttons.add(new KeyboardButton(from + " -> " + to,
                    ButtonAction.CONVERT_CUSTOM,
                    conversion.fromUnitId() + ":" + conversion.toUnitId()));
        }
        return toView(buttons, false);
    }

    /** Создает клавиатуру для удаления кастомных конверсий пользователей (
     * @param conversions )*/
    @NotNull
    public KeyboardView createCustomConversionDeleteList(long chatId, List<CustomConversion> conversions) {
        var buttons = new ArrayList<KeyboardButton>();
        for (var conversion : conversions) {
            var from = findUnitName(chatId, conversion.fromUnitId());
            var to = findUnitName(chatId, conversion.toUnitId());
            buttons.add(new KeyboardButton("Удалить: " + from + " -> " + to,
                    ButtonAction.DELETE_CUSTOM_CONV,
                    conversion.fromUnitId() + ":" + conversion.toUnitId()));
        }
        return toView(buttons, false);
    }

    /** Создает клавиатуру для обновления кастомных конверсий пользователей (
     * @param conversions )*/
    @NotNull
    public KeyboardView createCustomConversionUpdateList(long chatId, List<CustomConversion> conversions) {
        var buttons = new ArrayList<KeyboardButton>();
        for (var conversion : conversions) {
            var from = findUnitName(chatId, conversion.fromUnitId());
            var to = findUnitName(chatId, conversion.toUnitId());
            buttons.add(new KeyboardButton("Обновить: " + from + " -> " + to,
                    ButtonAction.UPDATE_CUSTOM_CONV,
                    conversion.fromUnitId() + ":" + conversion.toUnitId()));
        }
        return toView(buttons, false);
    }

    private String findUnitName(long chatId, long unitId) {
        return unitRepository.findAllAvailableToChat(chatId).stream()
                .filter(unit -> unit.id() == unitId)
                .map(this::getUnitDisplayName)
                .findFirst()
                .orElse("Неизвестная единица");
    }

    /**
     * Создаёт клавиатуру, соответствующую текущему состоянию диалога.
     *
     * @param context текущее состояние диалога
     * @return подходящая клавиатура или {@code null}, если она не нужна
     */
    @Nullable
    public KeyboardView createFor(ChatContext context, long chatId) {
        return switch (context.state()) {
            case IDLE -> createMainMenu();
            case AWAITING_SOURCE -> createSourceUnitKeyboard(context.conversionType(), chatId);
            case AWAITING_TARGET -> createTargetUnitKeyboard(context.conversionType(), context.fromUnit(), chatId);
            default -> null;
        };
    }

    /**
     * Возвращает единицы измерения выбранной категории.
     *
     * @param conversionType категория: CURRENCY, LENGTH, WEIGHT или TEMPERATURE
     * @return список единиц измерения; пустой список для неизвестной категории
     */
    @NotNull
    public List<ConversionUnit> unitsOf(@NotNull String conversionType, long chatId) {
        return unitRepository.findAllAvailableToChat(chatId).stream()
                .filter(unit -> unit.category().equalsIgnoreCase(conversionType))
                .toList();
    }

    /**
     * Задает клавиатурное отображение набора кнопок
     *
     * @param buttons - кнопки клавиатуры
     * @param isMain - является ли клавиатура главным меню
     * @return вид клавиатуры
     */
    private KeyboardView toView(List<KeyboardButton> buttons, Boolean isMain) {
        var rows = new ArrayList<KeyboardRow>();

        for (int i = 0; i < buttons.size(); i += 2) {
            rows.add(new KeyboardRow(
                    buttons.subList(i, Math.min(i + 2, buttons.size()))
            ));
        }

        if (!isMain) {
            rows.add(new KeyboardRow(List.of(
                    new KeyboardButton("В главное меню", ButtonAction.MENU, "")
            )));
        }

        return new KeyboardView(rows);
    }

    private String getUnitDisplayName(ConversionUnit unit) {
        return unit.isCustom() ? unit.name() : unit.code();
    }
}
