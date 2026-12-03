package ru.urfu.converterbot.service;

import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.models.CustomConversion;
import ru.urfu.converterbot.service.exceptions.InvalidUserInputException;
import ru.urfu.converterbot.service.models.fakeClasses.FakeCustomConversionRepository;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionUnitRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Тесты для ClientInputParser.
 */
public class ClientInputParserTest {
    /** Экземпляр парсера, создаваемый заново перед каждым тестом. */
    private ClientInputParser clientInputParser;

    /**
     * Создаёт новый парсер перед каждым тестом.
     */
    @BeforeEach
    void setUp() {
        var unitRepository = new FakeConversionUnitRepository();

        var usd = new ConversionUnit(1L, null, "USD", "Доллар США", "CURRENCY", List.of());
        var eur = new ConversionUnit(2L, null, "EUR", "Евро", "CURRENCY", List.of());
        var rub = new ConversionUnit(3L, null, "RUB", "Российский рубль", "CURRENCY", List.of());
        var cny = new ConversionUnit(4L, null, "CNY", "Китайский юань", "CURRENCY", List.of());
        var kzt = new ConversionUnit(5L, null, "KZT", "Казахстанский тенге", "CURRENCY", List.of());
        var celsius = new ConversionUnit(6L, null, "CELSIUS", "Градус Цельсия", "TEMPERATURE", List.of());
        var fahrenheit = new ConversionUnit(7L, null, "FAHRENHEIT", "Градус Фаренгейта", "TEMPERATURE", List.of());
        unitRepository.save(usd);
        unitRepository.save(eur);
        unitRepository.save(rub);
        unitRepository.save(cny);
        unitRepository.save(kzt);
        unitRepository.save(celsius);
        unitRepository.save(fahrenheit);

        clientInputParser = new ClientInputParser(unitRepository);
    }

    /**
     * Проверяет, что валюты корректно извлекаются из входного сообщения.
     * @throws InvalidUserInputException
     */
    @Test
    @DisplayName("Правильно извлек валюты из текста пользователя")
    void shouldParseValidMessagesWithCurrency() throws InvalidUserInputException {
        var result = clientInputParser
                .parse( "567 USD to CNY", 1);
        assertEquals("USD", result.from().code());
        assertEquals("CNY", result.to().code());
    }

    /**
     * Проверяет, что регистр букв в единицах измерения не важен.
     *
     * @param input входное сообщение, записанное в смешанном регистре
     * @throws InvalidUserInputException
     */
    @ParameterizedTest(name = "Вход: '{0}'")
    @ValueSource(strings = {
            "234 EuR to kzT",
            "763 eur to kzt",
    })
    @DisplayName("Считывает названия величин вне зависимости от регистра")
    void shouldParseValidMessagesWithLowercase(String input) throws InvalidUserInputException {
        var result = clientInputParser.parse(input, 1);
        assertEquals("EUR", result.from().code());
        assertEquals("KZT", result.to().code());
    }


    /**
     * Проверяет, что при неверном количестве слов бросается исключение.
     *
     * @param input входное сообщение со структурой, отличной от формата парсера
     */
    @ParameterizedTest(name = "Неверная длина: '{0}'")
    @ValueSource(strings = {
            "10 USD to",
            "10 USD to EUR now",
            "USD",
            ""
    })
    @DisplayName("Выбрасывает исключение при неверном количестве слов")
    void shouldThrowExceptionOnWrongLength(String input) {
        assertThrows(InvalidUserInputException.class, () -> clientInputParser.parse(input, 1));
    }

    /**
     * Проверяет, что неизвестная валюта отклоняется парсером.
     */
    @Test
    @DisplayName("Выбрасывает исключение для неизвестной валюты")
    void shouldThrowExceptionOnInvalidCurrency() {
        String input = "10 BTC to USD";

        assertThrows(InvalidUserInputException.class, () -> clientInputParser.parse(input, 1));
    }

    /**
     * Проверяет, что разделителем между единицами может быть только слово {@code to}.
     */
    @Test
    @DisplayName("Выбрасывает исключение, если разделитель не равен to")
    void shouldThrowExceptionOnWrongSeparator() {
        assertThrows(InvalidUserInputException.class,
                () -> clientInputParser.parse("10 USD XX EUR", 1));
    }

    /**
     * Проверяет, что единицы физических величин распознаются
     * наравне с валютами.
     * @throws InvalidUserInputException
     */
    @Test
    @DisplayName("Разбирает единицы физических величин")
    void shouldParsePhysicalUnits() throws InvalidUserInputException {
        var result = clientInputParser.parse("20 CELSIUS to FAHRENHEIT", 1);
        assertEquals("CELSIUS", result.from().code());
        assertEquals("FAHRENHEIT", result.to().code());
    }

    /**
     * Проверяет, что парсер распознает пользовательскую единицу измерения.
     */
    @Test
    @DisplayName("Распознаёт пользовательскую единицу измерения")
    void shouldParseCustomUnit() {
        var unitRepository = new FakeConversionUnitRepository();
        unitRepository.save(new ConversionUnit(0L, 1L, "c1_kk", "kk", "CUSTOM", List.of()));
        unitRepository.save(new ConversionUnit(0L, 1L, "c1_mm", "mm", "CUSTOM", List.of()));

        var parser = new ClientInputParser(unitRepository);
        var result = parser.parse("5 c1_kk to c1_mm", 1L);

        assertEquals(new BigDecimal("5"), result.value());
        assertTrue(result.from() instanceof ConversionUnit);
        assertTrue(result.to() instanceof ConversionUnit);
    }
}
