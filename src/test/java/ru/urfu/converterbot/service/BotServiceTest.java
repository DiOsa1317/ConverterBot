package ru.urfu.converterbot.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.service.converters.CurrencyConverter;
import ru.urfu.converterbot.service.converters.CustomConverter;
import ru.urfu.converterbot.service.converters.LengthConverter;
import ru.urfu.converterbot.service.converters.TemperatureConverter;
import ru.urfu.converterbot.service.converters.WeightConverter;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionHistoryRepository;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionRateRepository;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionUnitRepository;
import ru.urfu.converterbot.service.models.fakeClasses.FakeCustomConversionRepository;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для BotService.
 */
public class BotServiceTest {

    private BotService botService;
    private FakeConversionRateRepository rateRepo;
    private FakeConversionUnitRepository unitRepo;

    /**
     * Создаёт сервисы, заполняет тестовые коэффициенты,
     * создаёт конвертеры и диспетчер перед каждым тестом.
     */
    @BeforeEach
    void setUp() {
        var customRepo = new FakeCustomConversionRepository();
        var historyRepo = new FakeConversionHistoryRepository();

        rateRepo = new FakeConversionRateRepository();
        unitRepo = new FakeConversionUnitRepository();

        // Валюты
        unitRepo.save(new ConversionUnit(1L, null, "USD", "Доллар США", "CURRENCY", List.of()));
        unitRepo.save(new ConversionUnit(2L, null, "RUB", "Российский рубль", "CURRENCY", List.of()));
        unitRepo.save(new ConversionUnit(3L, null, "EUR", "Евро", "CURRENCY", List.of()));
        unitRepo.save(new ConversionUnit(4L, null, "CNY", "Китайский юань", "CURRENCY", List.of()));
        unitRepo.save(new ConversionUnit(5L, null, "KZT", "Казахстанский тенге", "CURRENCY", List.of()));

        // Длина
        unitRepo.save(new ConversionUnit(6L, null, "m", "Метр", "LENGTH", List.of()));
        unitRepo.save(new ConversionUnit(7L, null, "km", "Километр", "LENGTH", List.of()));
        unitRepo.save(new ConversionUnit(8L, null, "mi", "Миля", "LENGTH", List.of()));
        unitRepo.save(new ConversionUnit(9L, null, "cm", "Сантиметр", "LENGTH", List.of()));
        unitRepo.save(new ConversionUnit(10L, null, "in", "Дюйм", "LENGTH", List.of()));

        // Масса
        unitRepo.save(new ConversionUnit(11L, null, "kg", "Килограмм", "WEIGHT", List.of()));
        unitRepo.save(new ConversionUnit(12L, null, "g", "Грамм", "WEIGHT", List.of()));
        unitRepo.save(new ConversionUnit(13L, null, "t", "Тонна", "WEIGHT", List.of()));
        unitRepo.save(new ConversionUnit(14L, null, "lb", "Фунт", "WEIGHT", List.of()));

        // Температура
        unitRepo.save(new ConversionUnit(15L, null, "°C", "Градус Цельсия", "TEMPERATURE", List.of()));
        unitRepo.save(new ConversionUnit(16L, null, "°F", "Градус Фаренгейта", "TEMPERATURE", List.of()));
        unitRepo.save(new ConversionUnit(17L, null, "K", "Кельвин", "TEMPERATURE", List.of()));

        initializeCurrencyRates();
        initializeLengthRates();
        initializeWeightRates();
        initializeTemperatureRates();

        var parser = new ClientInputParser(unitRepo);
        var formatter = new BotMessageFormatter();

        var lengthConverter = new LengthConverter(rateRepo, unitRepo);
        var weightConverter = new WeightConverter(rateRepo, unitRepo);
        var currencyConverter = new CurrencyConverter(rateRepo, () -> null, unitRepo);
        var customConverter = new CustomConverter(customRepo, currencyConverter);
        var temperatureConverter = new TemperatureConverter(rateRepo, unitRepo);

        botService = new BotService(
                currencyConverter,
                lengthConverter,
                weightConverter,
                temperatureConverter,
                customConverter,
                parser,
                formatter,
                historyRepo
        );
    }

    /**
     * Сохраняет коэффициент конвертации в фейковый репозиторий.
     */
    private void saveRate(
            String fromCode,
            String toCode,
            String multiplier,
            String offset
    ) {
        rateRepo.saveOrUpdate(new ConversionRate(
                fromCode,
                toCode,
                new BigDecimal(multiplier),
                new BigDecimal(offset)
        ));
    }

    /**
     * Заполняет тестовые курсы валют.
     */
    private void initializeCurrencyRates() {
        saveRate("RUB", "EUR", "0.0104306938", "0");
        saveRate("RUB", "USD", "0.0118565734", "0");
        saveRate("RUB", "CNY", "0.0797734434", "0");
        saveRate("RUB", "KZT", "0.5235602094", "0");

        saveRate("USD", "RUB", "84.3414", "0");
    }

    /**
     * Заполняет тестовые коэффициенты длины.
     */
    private void initializeLengthRates() {
        saveRate("m", "km", "0.001", "0");
        saveRate("m", "mi", "0.0006213712", "0");
        saveRate("m", "cm", "100", "0");
        saveRate("m", "in", "39.3700787402", "0");

        saveRate("cm", "m", "0.01", "0");
    }

    /**
     * Заполняет тестовые коэффициенты массы.
     */
    private void initializeWeightRates() {
        saveRate("kg", "g", "1000", "0");
        saveRate("kg", "t", "0.001", "0");
        saveRate("kg", "lb", "2.2046226218", "0");
    }

    /**
     * Заполняет тестовые коэффициенты температуры.
     */
    private void initializeTemperatureRates() {
        saveRate("°C", "°F", "1.8", "32");
        saveRate("°C", "K", "1", "273.15");
    }

    /**
     * Проверяет формат ответа на успешный перевод.
     */
    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "10.000 USD to RUB, 10.0000 USD = 843.4140 RUB",
            "100 cm to m, 100.0000 cm = 1.0000 m",
            "100 °C to °F, 100.0000 °C = 212.0000 °F"
    })
    @DisplayName("Форматирует результат четырьмя знаками после запятой")
    void shouldFormatResult(String request, String expected) {
        assertEquals(expected, botService.processBotResponse(1, request));
    }

    @Test
    @DisplayName("Возвращает справку по валютам")
    void shouldReturnCurrencyHelp() {
        String result = botService.processBotResponse(1, "/currency");
        assertTrue(result.contains("Актуальные курсы валют:"));
        assertTrue(result.contains("1 RUB = 0.0104 EUR"));
        assertTrue(result.contains("1 RUB = 0.0119 USD"));
        assertTrue(result.contains("1 RUB = 0.0798 CNY"));
        assertTrue(result.contains("1 RUB = 0.5236 KZT"));
        assertTrue(result.contains("Время последнего обновления неизвестно."));
    }

    @Test
    @DisplayName("Возвращает справку по длинам")
    void shouldReturnLengthHelp() {
        assertEquals(
                "Величины длины:\n"
                        + "1 m = 0.0010 km\n"
                        + "1 m = 0.0006 mi\n"
                        + "1 m = 100.0000 cm\n"
                        + "1 m = 39.3701 in\n",
                botService.processBotResponse(1, "/length")
        );
    }

    @Test
    @DisplayName("Возвращает справку по весам")
    void shouldReturnWeightHelp() {
        assertEquals(
                "Величины веса:\n"
                        + "1 kg = 1000.0000 g\n"
                        + "1 kg = 0.0010 t\n"
                        + "1 kg = 2.2046 lb\n",
                botService.processBotResponse(1, "/weight")
        );
    }

    @Test
    @DisplayName("Возвращает справку по температурам")
    void shouldReturnTemperatureHelp() {
        String result = botService.processBotResponse(1, "/temperature");
        assertTrue(result.contains("°C"));
        assertTrue(result.contains("°F"));
        assertTrue(result.contains("K"));
    }

    /**
     * Проверяет, что на некорректный ввод диспетчер возвращает ответ,
     * а не выбрасывает исключение.
     */
    @ParameterizedTest(name = "Некорректный ввод: ''{0}''")
    @ValueSource(strings = {
            "привет",
            "10 USD to",
            "10 BTC to USD",
            "abc USD to EUR",
            "10 km to kg"
    })
    @DisplayName("Не выбрасывает исключение на некорректный ввод")
    void shouldNotThrowOnInvalidInput(String message) {
        assertDoesNotThrow(() -> botService.processBotResponse(1, message));
    }

    /**
     * Проверяет обработку null.
     */
    @Test
    @DisplayName("Не выбрасывает исключение на null")
    void shouldNotThrowOnNull() {
        assertDoesNotThrow(() -> botService.processBotResponse(1, null));
    }
}
