package ru.urfu.converterbot.keyboard.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.keyboard.KeyboardFactory;
import ru.urfu.converterbot.keyboard.models.ChatContext;
import ru.urfu.converterbot.keyboard.models.State;
import ru.urfu.converterbot.service.ConversionDataService;
import ru.urfu.converterbot.service.HistoryDataService;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionHistoryRepository;
import ru.urfu.converterbot.service.models.fakeClasses.FakeCustomConversionRepository;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionUnitRepository;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты обработчика нажатий на клавиатуру {@link ActionProcessor}.
 */
class ActionProcessorTest {
    /**
     * Сервис состояний диалога.
     */
    private ConversionStateService stateService;
    /**
     * Обработчик действий, создаваемый перед каждым тестом.
     */
    private ActionProcessor processor;
    private FakeConversionHistoryRepository historyRepository;

    /**
     * Создаёт сервисы перед каждым тестом.
     */
    @BeforeEach
    void setUp() {
        stateService = new ConversionStateService();
        historyRepository = new FakeConversionHistoryRepository();
        var unitRepository = new FakeConversionUnitRepository();
        var customRepo = new FakeCustomConversionRepository();
        var conversionDataService = new ConversionDataService(customRepo, unitRepository);
        var historyDataService = new HistoryDataService(historyRepository);
        processor = new ActionProcessor(stateService,
                new KeyboardFactory(unitRepository), (chatId, msg) -> "RESULT:" + msg,
                conversionDataService, historyDataService);
    }

    /**
     * Проверяет выбор типа конвертации.
     */
    @Test
    @DisplayName("TYPE:CURRENCY -> AWAITING_NUMBER")
    void typeSelection() {
        processor.handle(1L, "TYPE:CURRENCY");
        assertEquals(State.AWAITING_NUMBER, stateService.getChatContext(1L).state());
    }

    /**
     * Проверяет выбор исходной единицы.
     */
    @Test
    @DisplayName("FROM -> AWAITING_TARGET")
    void fromSelection() {
        stateService.updateContext(1L, new ChatContext(State.AWAITING_SOURCE,
                "CURRENCY", "100", null, null));
        var reply = processor.handle(1L, "FROM:USD");
        assertEquals(State.AWAITING_TARGET, stateService.getChatContext(1L).state());
        assertEquals("Выберите конечную единицу:", reply.text());
        assertNotNull(reply.keyboard());
    }

    /**
     * Проверяет конвертацию при выборе целевой единицы.
     */
    @Test
    @DisplayName("TO -> конвертация и сброс состояния")
    void toSelection() {
        stateService.updateContext(1L, new ChatContext(State.AWAITING_TARGET,
                "CURRENCY", "100", "USD", null));
        var reply = processor.handle(1L, "TO:EUR");
        assertEquals("RESULT:100 USD to EUR", reply.text());
        assertNull(reply.keyboard());
        assertEquals(State.IDLE, stateService.getChatContext(1L).state());
    }

    /**
     * Проверяет сообщение об устаревшей кнопке.
     */
    @Test
    @DisplayName("Устаревшая кнопка -> сообщение об устаревании")
    void stale() {
        stateService.reset(1L);
        var reply = processor.handle(1L, "FROM:USD");
        assertEquals("Эта кнопка устарела. Введите /menu, чтобы начать заново.", reply.text());
        assertNull(reply.keyboard());
    }

    /**
     * Проверяет возврат главного меню по команде MENU.
     */
    @Test
    @DisplayName("MENU -> главное меню")
    void menu() {
        var reply = processor.handle(1L, "MENU");
        assertEquals("Выберите тип перевода:", reply.text());
        assertNotNull(reply.keyboard());
    }

    /**
     * Проверяет отображение истории переводов
     */
    @Test
    @DisplayName("HISTORY -> отображение сохранённых конвертаций")
    void historyWithRecords() {
        historyRepository.save(1L, "100 USD to RUB", "100 USD = 8434.1400 RUB");
        historyRepository.save(1L, "50 EUR to RUB", "50 EUR = 4675.0000 RUB");

        var reply = processor.handle(1L, "HISTORY");

        assertEquals("Ваша история переводов (страница 1 из 1):\n\n1. 100 USD to RUB → 100 USD = 8434.1400 RUB   (25.11.2026, 12:13)\n2. 50 EUR to RUB → 50 EUR = 4675.0000 RUB   (25.11.2026, 12:13)\n", reply.text());
        assertNotNull(reply.keyboard());
        assertEquals(State.IDLE, stateService.getChatContext(1L).state());
    }

    @Test
    @DisplayName("HISTORY -> не отображает историю другого чата")
    void historyDoesNotShowOtherChatRecords() {
        var otherHistoryRepository = new FakeConversionHistoryRepository();
        var otherUnitRepository = new FakeConversionUnitRepository();
        var otherCustomRepo = new FakeCustomConversionRepository();
        var otherConversionDataService = new ConversionDataService(otherCustomRepo, otherUnitRepository);
        var otherHistoryDataService = new HistoryDataService(otherHistoryRepository);
        var otherProcessor = new ActionProcessor(new ConversionStateService(), new KeyboardFactory(otherUnitRepository),
                (chatId, msg) -> "RESULT:" + msg, otherConversionDataService, otherHistoryDataService);
        otherHistoryRepository.save(2L, "100 USD to RUB", "8434.1400 RUB");

        var reply = otherProcessor.handle(1L, "HISTORY");

        assertEquals("История конвертаций пока пуста.", reply.text());
        assertNotNull(reply.keyboard());
    }
}
