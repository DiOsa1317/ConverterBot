package ru.urfu.converterbot.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.service.converters.CurrencyConverter;
import ru.urfu.converterbot.service.converters.CustomConverter;
import ru.urfu.converterbot.service.converters.LengthConverter;
import ru.urfu.converterbot.service.converters.TemperatureConverter;
import ru.urfu.converterbot.service.converters.WeightConverter;
import ru.urfu.converterbot.service.models.QuantityType;
import ru.urfu.converterbot.service.models.CurrencyType;
import ru.urfu.converterbot.service.models.LengthType;
import ru.urfu.converterbot.service.models.TemperatureType;
import ru.urfu.converterbot.service.models.WeightType;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionHistoryRepository;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionRateRepository;
import ru.urfu.converterbot.service.models.fakeClasses.FakeCustomConversionRepository;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для BotService.
 */
public class BotServiceTest {

    private BotService botService;
    private FakeConversionRateRepository rateRepo;

    /**
     * Создаёт репозитории, заполняет тестовые коэффициенты,
     * создаёт конвертеры и диспетчер перед каждым тестом.
     */
    @BeforeEach
    void setUp() {
        var customRepo = new FakeCustomConversionRepository();
        var historyRepo = new FakeConversionHistoryRepository();

        rateRepo = new FakeConversionRateRepository();
        initializeCurrencyRates();
        initializeLengthRates();
        initializeWeightRates();
        initializeTemperatureRates();

        var parser = new ClientInputParser(customRepo);
        var formatter = new BotMessageFormatter();

        var lengthConverter = new LengthConverter(rateRepo);
        var weightConverter = new WeightConverter(rateRepo);
        var currencyConverter = new CurrencyConverter(rateRepo, () -> null);
        var customConverter = new CustomConverter(customRepo);
        var temperatureConverter = new TemperatureConverter(rateRepo);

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
            QuantityType from,
            QuantityType to,
            String multiplier,
            String offset
    ) {
        rateRepo.saveOrUpdate(new ConversionRate(
                from.getCode(),
                to.getCode(),
                new BigDecimal(multiplier),
                new BigDecimal(offset)
        ));
    }

    /**
     * Заполняет тестовые курсы валют.
     */
    private void initializeCurrencyRates() {
        saveRate(CurrencyType.RUB, CurrencyType.EUR, "0.0104306938", "0");
        saveRate(CurrencyType.RUB, CurrencyType.USD, "0.0118565734", "0");
        saveRate(CurrencyType.RUB, CurrencyType.CNY, "0.0797734434", "0");
        saveRate(CurrencyType.RUB, CurrencyType.KZT, "0.5235602094", "0");

        saveRate(CurrencyType.USD, CurrencyType.RUB, "84.3414", "0");
    }

    /**
     * Заполняет тестовые коэффициенты длины.
     */
    private void initializeLengthRates() {
        saveRate(LengthType.METER, LengthType.KILOMETER, "0.001", "0");
        saveRate(LengthType.METER, LengthType.MILE, "0.0006213712", "0");
        saveRate(LengthType.METER, LengthType.CENTIMETER, "100", "0");
        saveRate(LengthType.METER, LengthType.INCH, "39.3700787402", "0");

        saveRate(LengthType.CENTIMETER, LengthType.METER, "0.01", "0");
    }

    /**
     * Заполняет тестовые коэффициенты массы.
     */
    private void initializeWeightRates() {
        saveRate(WeightType.KILOGRAM, WeightType.GRAM, "1000", "0");
        saveRate(WeightType.KILOGRAM, WeightType.TON, "0.001", "0");
        saveRate(WeightType.KILOGRAM, WeightType.POUND, "2.2046226218", "0");
    }

    /**
     * Заполняет тестовые коэффициенты температуры.
     */
    private void initializeTemperatureRates() {
        saveRate(TemperatureType.CELSIUS, TemperatureType.FAHRENHEIT, "1.8", "32");
        saveRate(TemperatureType.CELSIUS, TemperatureType.KELVIN, "1", "273.15");
    }

    /**
     * Проверяет формат ответа на успешный перевод.
     */
    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "10.000 USD to RUB, 10.0000 USD = 843.4140 RUB",
            "100 CENTIMETER to METER, 100.0000 cm = 1.0000 m",
            "100 CELSIUS to FAHRENHEIT, 100.0000 °C = 212.0000 °F"
    })
    @DisplayName("Форматирует результат четырьмя знаками после запятой")
    void shouldFormatResult(String request, String expected) {
        assertEquals(expected, botService.processBotResponse(1, request));
    }

    @Test
    @DisplayName("Возвращает справку по валютам")
    void shouldReturnCurrencyHelp() {
        assertEquals(
                "Актуальные курсы валют:\n"
                        + "1 RUB = 0.0104 EUR\n"
                        + "1 RUB = 0.0119 USD\n"
                        + "1 RUB = 0.0798 CNY\n"
                        + "1 RUB = 0.5236 KZT\n\n"
                        + "Время последнего обновления неизвестно.\n",
                botService.processBotResponse(1, "/currency")
        );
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
        assertEquals(
                "Величины температур:\n"
                        + "1 °C = 1.0000 °C\n"
                        + "1 °C = 33.8000 °F\n"
                        + "1 °C = 274.1500 K\n",
                botService.processBotResponse(1, "/temperature")
        );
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
            "10 KILOMETER to KILOGRAM"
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