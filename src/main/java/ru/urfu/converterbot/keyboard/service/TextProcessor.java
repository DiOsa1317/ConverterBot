package ru.urfu.converterbot.keyboard.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.NotNull;

import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.models.CustomConversion;
import ru.urfu.converterbot.domain.repository.ConversionHistoryRepository;
import ru.urfu.converterbot.domain.repository.CustomConversionRepository;
import ru.urfu.converterbot.domain.repository.ConversionUnitRepository;
import ru.urfu.converterbot.keyboard.KeyboardFactory;
import ru.urfu.converterbot.keyboard.models.BotReply;
import ru.urfu.converterbot.keyboard.models.ChatContext;
import ru.urfu.converterbot.keyboard.models.ChatContextBuilder;
import ru.urfu.converterbot.keyboard.models.State;
import ru.urfu.converterbot.service.BotResponseProcessor;
import ru.urfu.converterbot.service.MessageFormatter;

/**
 * Обработчик текстовых сообщений пользователя
 */
public class TextProcessor implements MessageProcessor {

    private static final String MENU_COMMAND = "/menu";
    private static final String START_COMMAND = "/start";
    private static final String HELP_COMMAND = "/help";

    private static final BigDecimal MAX_VALUE = new BigDecimal("1000000000");

    private static final String INVALID_NUMBER_TEXT = "Неверный формат числа. ";
    private static final String NUMBER_EXAMPLE_TEXT = "Введите число. Например: 100";
    private static final String MENU_HINT_TEXT = "Используйте кнопки меню для выбора типа перевода.";

    private static final String WRONG_CUSTOM_CONV_NAME =
            "Название должно содержать только латинские буквы и _. Попробуйте ещё раз.";
    private static final String WRONG_MESSAGE_FORMAT_TEXT = "Ошибка формата. Введите число, например, 250 или 50.5.";
    private static final String COURSE_SHOULD_BE_GREATER_THAN_ZERO = "Курс должен быть больше 0.";

    private static final String HISTORY_COMMAND = "/history";
    private static final DateTimeFormatter HISTORY_DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");

    private static final int PAGE_SIZE = 5;

    private final ConversionStateService stateService;

    private final KeyboardFactory keyboardFactory;

    private final BotResponseProcessor processor;

    private final MessageFormatter formatter;

    private final CustomConversionRepository customConversionRepository;
    private final ConversionHistoryRepository historyRepository;
    private final ConversionUnitRepository unitRepository;

    /**
     * Создаёт сервис диалога.
     *
     * @param stateService    хранилище состояний
     * @param keyboardFactory фабрика клавиатур
     * @param processor       готовит ответ бота
     */
    public TextProcessor(@NotNull ConversionStateService stateService,
                         @NotNull KeyboardFactory keyboardFactory,
                         @NotNull BotResponseProcessor processor,
                         @NotNull MessageFormatter messageFormatter,
                         @NotNull CustomConversionRepository customConversionRepository,
                         @NotNull ConversionHistoryRepository historyRepository,
                         @NotNull ConversionUnitRepository unitRepository) {
        this.stateService = stateService;
        this.keyboardFactory = keyboardFactory;
        this.processor = processor;
        this.formatter = messageFormatter;
        this.customConversionRepository = customConversionRepository;
        this.historyRepository = historyRepository;
        this.unitRepository = unitRepository;
    }

    @Override
    public BotReply handle(long chatId, @Nullable String text) {
        var context = stateService.getChatContext(chatId);
        if (text == null || text.isBlank()) {
            if (context.state() == State.AWAITING_NUMBER) {
                return new BotReply(NUMBER_EXAMPLE_TEXT);
            }
            return new BotReply(MENU_HINT_TEXT, keyboardFactory.createMainMenu());
        }
        if (text.equalsIgnoreCase(START_COMMAND)) {
            stateService.reset(chatId);
            return new BotReply(formatter.start() + MENU_HINT_TEXT, keyboardFactory.createMainMenu());
        }

        if (text.equalsIgnoreCase(MENU_COMMAND)) {
            stateService.reset(chatId);
            return replyFor(chatId, stateService.getChatContext(chatId));
        }

        if (text.equalsIgnoreCase(HELP_COMMAND)) {
            stateService.reset(chatId);
            return new BotReply(formatter.help() + MENU_HINT_TEXT, keyboardFactory.createMainMenu());
        }

        if (text.equalsIgnoreCase(HISTORY_COMMAND)) {
            stateService.reset(chatId);
            return showHistoryPage(chatId, 0);
        }

        if (context.state() == State.AWAITING_NUMBER) {
            return handleNumber(chatId, context, text);
        }

        if (context.state() == State.AWAITING_CUSTOM_FROM) {
            return handleCustomFrom(chatId, text);
        }

        if (context.state() == State.AWAITING_CUSTOM_TO) {
            return handleCustomTo(chatId, context, text);
        }

        if (context.state() == State.AWAITING_CUSTOM_RATE) {
            return handleCustomRate(chatId, context, text);
        }

        if (context.state() == State.AWAITING_CUSTOM_CONVERT_NUMBER) {
            return handleCustomConvertNumber(chatId, context, text);
        }

        if (context.state() == State.AWAITING_UPDATE_CUSTOM_RATE) {
            return handleUpdateCustomRate(chatId, context, text);
        }



        return new BotReply(
                processor.processBotResponse(chatId, text) + System.lineSeparator() + MENU_HINT_TEXT,
                keyboardFactory.createMainMenu()
        );
    }

    /**
     * Обрабатывает сообщение-число
     *
     * @param chatId  - id чата
     * @param context - контекст чата
     * @param text    - сообщение пользователя
     * @return ответ бота
     *
     */
    private BotReply handleNumber(long chatId, ChatContext context, String text) {
        var number = parseNumber(text);
        if (number.isEmpty()) {
            return new BotReply(INVALID_NUMBER_TEXT + promptFor(context), null);
        }
        return moveTo(chatId, new ChatContextBuilder().state(State.AWAITING_SOURCE)
                .conversionType(context.conversionType())
                .number(number.get().toPlainString())
                .build());
    }

    private BotReply handleCustomFrom(long chatId, String text) {
        var from = text.trim();
        if (!from.matches("^[a-zA-Z_]+$")) {
            return new BotReply(WRONG_CUSTOM_CONV_NAME);
        }
        if (unitExists(chatId, from)) {
            return new BotReply("Такая единица уже существует. Введите другое название.");
        }
        stateService.updateContext(chatId,
                new ChatContext(State.AWAITING_CUSTOM_TO, null, from, null, null));
        return new BotReply("Отлично. Теперь укажите целевую единицу (например, calorie).");
    }

    private BotReply handleCustomTo(long chatId, ChatContext context, String text) {
        var to = text.trim();
        if (!to.matches("^[a-zA-Z_]+$")) {
            return new BotReply(WRONG_CUSTOM_CONV_NAME);
        }
        if (unitExists(chatId, to)) {
            return new BotReply("Такая единица уже существует. Введите другое название.");
        }
        var from = context.number();
        if (from.equalsIgnoreCase(to)) {
            return new BotReply("Исходная и целевая единицы должны отличаться.");
        }
        stateService.updateContext(chatId,
                new ChatContext(State.AWAITING_CUSTOM_RATE, null, from, to, null));
        return new BotReply("Укажите курс: сколько " + to + " содержится в 1 " + from + "?");
    }

    private boolean unitExists(long chatId, String name) {
        return unitRepository.findAllAvailableToChat(chatId).stream()
                .anyMatch(unit -> unit.code().equalsIgnoreCase(name)
                        || unit.name().equalsIgnoreCase(name)
                        || unit.aliases().stream().anyMatch(alias -> alias.equalsIgnoreCase(name)));
    }

    private BotReply handleCustomRate(long chatId, ChatContext context, String text) {
        var rateStr = text.trim().replace(',', '.');
        BigDecimal rate;
        try {
            rate = new BigDecimal(rateStr);
        } catch (NumberFormatException e) {
            return new BotReply(WRONG_MESSAGE_FORMAT_TEXT);
        }
        if (rate.signum() <= 0) {
            return new BotReply(COURSE_SHOULD_BE_GREATER_THAN_ZERO);
        }
        var from = context.number();
        var to = context.fromUnit();

        var fromUnit = findOrCreateUnit(chatId, from);
        var toUnit = findOrCreateUnit(chatId, to);

        if (fromUnit.isEmpty() || toUnit.isEmpty()) {
            return new BotReply("Не удалось найти или создать единицы измерения.");
        }
        if (fromUnit.get().id() == toUnit.get().id()) {
            return new BotReply("Исходная и целевая единицы должны отличаться.");
        }

        var conversion = new CustomConversion(
                fromUnit.get().id(),
                toUnit.get().id(),
                rate,
                chatId
        );

        if (!customConversionRepository.save(conversion)) {
            return new BotReply("Не удалось сохранить конверсию. Возможно, она уже существует.");
        }

        stateService.reset(chatId);
        return new BotReply("Готово! 1 " + fromUnit.get().name() + " = " + rate + " "
                + toUnit.get().name() + System.lineSeparator()
                + MENU_HINT_TEXT, keyboardFactory.createMainMenu());
    }

    private BotReply handleUpdateCustomRate(long chatId, ChatContext context, String text) {
        var rateStr = text.trim().replace(',', '.');
        BigDecimal rate;
        try {
            rate = new BigDecimal(rateStr);
        } catch (NumberFormatException e) {
            return new BotReply(WRONG_MESSAGE_FORMAT_TEXT);
        }
        if (rate.signum() <= 0) {
            return new BotReply(COURSE_SHOULD_BE_GREATER_THAN_ZERO);
        }

        long fromId;
        long toId;
        try {
            fromId = Long.parseLong(context.number());
            toId = Long.parseLong(context.fromUnit());
        } catch (NumberFormatException e) {
            return new BotReply("Некорректные идентификаторы единиц.");
        }

        var from = findUnitById(chatId, fromId);
        var to = findUnitById(chatId, toId);
        if (from.isEmpty() || to.isEmpty()) {
            return new BotReply("Одна из единиц недоступна в этом чате.");
        }

        boolean updated = customConversionRepository.updateCustomConversion(chatId, fromId, toId, rate);
        if (!updated) {
            return new BotReply("Не удалось обновить конверсию.");
        }

        stateService.reset(chatId);
        return new BotReply("Готово! 1 " + from.get().name() + " = " + rate + " "
                + to.get().name() + System.lineSeparator()
                + MENU_HINT_TEXT, keyboardFactory.createMainMenu());
    }

    private BotReply handleCustomConvertNumber(long chatId, ChatContext context, String text) {
        var valueStr = text.trim().replace(',', '.');
        BigDecimal value;
        try {
            value = new BigDecimal(valueStr);
        } catch (NumberFormatException e) {
            return new BotReply(WRONG_MESSAGE_FORMAT_TEXT);
        }

        long fromId;
        long toId;
        try {
            fromId = Long.parseLong(context.number());
            toId = Long.parseLong(context.fromUnit());
        } catch (NumberFormatException e) {
            return new BotReply("Некорректные идентификаторы единиц.");
        }

        var from = findUnitById(chatId, fromId);
        var to = findUnitById(chatId, toId);
        if (from.isEmpty() || to.isEmpty()) {
            return new BotReply("Одна из единиц недоступна в этом чате.");
        }

        BigDecimal result;
        var conv = customConversionRepository.findByChatIdFromAndAndTo(chatId, fromId, toId);
        if (conv.isPresent()) {
            result = value.multiply(conv.get().rate()).setScale(4, RoundingMode.HALF_UP);
        } else {
            var reverse = customConversionRepository.findByChatIdFromAndAndTo(chatId, toId, fromId);
            if (!reverse.isPresent()) {
                return new BotReply("Нет прямого курса между " + from.get().name() + " и "
                        + to.get().name() + ".", keyboardFactory.createMainMenu());
            }
            result = value.divide(reverse.get().rate(), 4, RoundingMode.HALF_UP);
        }

        var formatted = value + " " + from.get().name() + " = " + result + " " + to.get().name();
        historyRepository.save(chatId,
                value + " " + from.get().name() + " to " + to.get().name(),
                formatted);
        stateService.reset(chatId);
        return new BotReply(value + " " + from.get().name() + " = " + result + " "
                + to.get().name() + System.lineSeparator()
                + MENU_HINT_TEXT, keyboardFactory.createMainMenu());
    }

    private Optional<ConversionUnit> findOrCreateUnit(long chatId, String name) {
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

    private Optional<ConversionUnit> findUnitById(long chatId, long unitId) {
        return unitRepository.findAllAvailableToChat(chatId).stream()
                .filter(unit -> unit.id() == unitId)
                .findFirst();
    }

    /**
     * Превращает число-строку в число
     *
     * @param text - строка, приводимая к числу
     * @return число после парсинга или Optional.empty(), если ввод не подходит под критерии
     *
     */
    private Optional<BigDecimal> parseNumber(String text) {
        try {
            var value = new BigDecimal(text.trim().replace(',', '.'));
            var inRange = value.signum() >= 0 && value.compareTo(MAX_VALUE) < 0;
            return inRange ? Optional.of(value) : Optional.empty();
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    /**
     * Возвращает ответ для пользователя и перемещает на следующий этап
     *
     * @param chatId - id чата
     * @param next   - следующий контекст чата
     * @return ответ бота
     *
     */
    private BotReply moveTo(long chatId, ChatContext next) {
        stateService.updateContext(chatId, next);
        return replyFor(chatId, next);
    }

    /**
     * Подбирает ответ для пользователя в зависимости от контекста
     *
     * @param context - следующий контекст чата
     * @return ответ бота
     *
     */
    private BotReply replyFor(long chatId, ChatContext context) {
        return new BotReply(promptFor(context), keyboardFactory.createFor(context, chatId));
    }

    /**
     * Подбирает строковую часть ответа для пользователя в зависимости от контекста
     *
     * @param context - следующий контекст чата
     * @return строковая часть ответа
     *
     */
    private String promptFor(ChatContext context) {
        return switch (context.state()) {
            case IDLE -> "Выберите тип перевода:";
            case AWAITING_NUMBER -> "Введите число x, где 0 <= x < 10^9. "
                    + "Дробные числа вводите через точку.";
            case AWAITING_SOURCE -> "Выберите стартовую единицу:";
            case AWAITING_TARGET -> "Выберите конечную единицу:";
            case AWAITING_CUSTOM_FROM -> "Введите название исходной единицы (латиница и _):";
            case AWAITING_CUSTOM_TO -> "Введите название целевой единицы (латиница и _):";
            case AWAITING_CUSTOM_RATE -> "Введите курс конверсии (число больше 0):";
            case AWAITING_CUSTOM_CONVERT_NUMBER -> "Введите число для конвертации:";
            case AWAITING_UPDATE_CUSTOM_RATE -> "Введите обновленный курс конверсии (число больше 0):";
            case CUSTOM_CONVERSIONS_MENU -> "Прямые конверсии кастомных единиц";
        };
    }

    /**
     * Формирует страницу истории конвертаций.
     *
     * @param chatId идентификатор чата
     * @param page номер страницы, начиная с нуля
     * @return сообщение с историей и клавиатурой
     */
    private BotReply showHistoryPage(long chatId, int page) {
        int total = historyRepository.count(chatId);
        if (total == 0) {
            return new BotReply("История конвертаций пока пуста.",
                    keyboardFactory.createMainMenu());
        }

        int totalPages = (total + PAGE_SIZE - 1) / PAGE_SIZE;
        if (page < 0 || page >= totalPages) {
            return new BotReply("Такой страницы истории нет.", keyboardFactory.createMainMenu());
        }

        var history = historyRepository.findPage(
                chatId,
                PAGE_SIZE,
                page * PAGE_SIZE
        );
        StringBuilder message = new StringBuilder();

        message.append("Ваша история переводов (страница ")
                .append(page + 1)
                .append(" из ")
                .append(totalPages)
                .append("):\n\n");

        int number = page * PAGE_SIZE + 1;

        for (var entry : history) {
            message.append(number++)
                    .append(". ")
                    .append(entry.input())
                    .append(" → ")
                    .append(entry.result())
                    .append("   ")
                    .append("(" + entry.createdAt().format(HISTORY_DATE_FORMAT) + ")")
                    .append("\n");
        }

        return new BotReply(
                message.toString(),
                keyboardFactory.createHistoryKeyboard(page, totalPages)
        );
    }
}
