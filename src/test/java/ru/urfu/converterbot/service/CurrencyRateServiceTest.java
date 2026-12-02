package ru.urfu.converterbot.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionRateRepository;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionUnitRepository;
import ru.urfu.converterbot.service.models.fakeClasses.FakeHttpClient;
import ru.urfu.converterbot.service.models.fakeClasses.FakeHttpResponse;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты сервиса получения и обновления курсов валют.
 */
class CurrencyRateServiceTest {

    private static final String FRANKFURTER_JSON_USD_BASE = """
            [
              {"date":"2026-10-24","base":"USD","quote":"USD","rate":1.0},
              {"date":"2026-10-24","base":"USD","quote":"EUR","rate":0.925},
              {"date":"2026-10-24","base":"USD","quote":"RUB","rate":90.5},
              {"date":"2026-10-24","base":"USD","quote":"CNY","rate":7.25},
              {"date":"2026-10-24","base":"USD","quote":"KZT","rate":500.0}
            ]
            """;

    private FakeConversionRateRepository rateRepository;
    private FakeConversionUnitRepository unitRepository;

    @BeforeEach
    void setUp() {
        rateRepository = new FakeConversionRateRepository();
        unitRepository = new FakeConversionUnitRepository();

        var usd = new ConversionUnit(1L, null, "USD", "Доллар США", "CURRENCY", List.of());
        var eur = new ConversionUnit(2L, null, "EUR", "Евро", "CURRENCY", List.of());
        var rub = new ConversionUnit(3L, null, "RUB", "Российский рубль", "CURRENCY", List.of());
        var cny = new ConversionUnit(4L, null, "CNY", "Китайский юань", "CURRENCY", List.of());
        var kzt = new ConversionUnit(5L, null, "KZT", "Казахстанский тенге", "CURRENCY", List.of());
        unitRepository.save(usd);
        unitRepository.save(eur);
        unitRepository.save(rub);
        unitRepository.save(cny);
        unitRepository.save(kzt);
    }

    private CurrencyRateService createServiceWithResponse(int statusCode, String body) {
        var response = new FakeHttpResponse(statusCode, body);

        return new CurrencyRateService(
                unitRepository,
                rateRepository,
                new FakeHttpClient(response)
        );
    }

    private CurrencyRateService createServiceWithException(IOException exception) {
        return new CurrencyRateService(
                unitRepository,
                rateRepository,
                new FakeHttpClient(exception)
        );
    }

    @Test
    @DisplayName("Успешно обновляет курсы и сохраняет их в репозитории")
    void testUpdateRatesSuccess() {
        CurrencyRateService service =
                createServiceWithResponse(200, FRANKFURTER_JSON_USD_BASE);

        var result = service.updateRates();

        assertTrue(result, "Обновление должно пройти успешно");
        assertNotNull(service.lastUpdated(),
                "Время последнего обновления должно быть установлено");

        var savedRates = rateRepository.findAll();

        assertFalse(savedRates.isEmpty(), "Курсы должны сохраниться в репозитории");

        // Проверяем, что курсы сохранены для всех валют.
        for (var from : unitRepository.findAllStandard()) {
            for (var to : unitRepository.findAllStandard()) {
                assertTrue(
                        rateRepository.findByCodes(from.code(), to.code()).isPresent(),
                        "Отсутствует курс " + from.code() + " -> " + to.code()
                );
            }
        }
    }

    @Test
    @DisplayName("Возвращает false при HTTP-ошибке и не сохраняет курсы")
    void testUpdateRatesHttpError() {
        CurrencyRateService service =
                createServiceWithResponse(500, "Internal Server Error");

        var result = service.updateRates();

        assertFalse(result);
        assertNull(service.lastUpdated(),
                "Время обновления не должно устанавливаться при ошибке");
        assertTrue(rateRepository.findAll().isEmpty(),
                "При HTTP-ошибке курсы не должны сохраняться");
    }

    @Test
    @DisplayName("Не падает с исключением при сетевой ошибке")
    void testUpdateRatesNetworkException() {
        CurrencyRateService service =
                createServiceWithException(new IOException("Network error"));

        assertDoesNotThrow(() -> {
            var result = service.updateRates();
            assertFalse(result);
        });

        assertNull(service.lastUpdated(),
                "Время обновления не должно устанавливаться при сетевой ошибке");
        assertTrue(rateRepository.findAll().isEmpty(),
                "При сетевой ошибке курсы не должны сохраняться");
    }

    @Test
    @DisplayName("start запускает первичное обновление курсов")
    void testStartTriggersInitialUpdate() {
        CurrencyRateService service =
                createServiceWithResponse(200, FRANKFURTER_JSON_USD_BASE);

        assertNull(service.lastUpdated(),
                "До вызова start() время обновления должно быть null");

        try {
            service.start();

            assertNotNull(service.lastUpdated(),
                    "После start() время обновления должно быть установлено");
        } finally {
            service.stop();
        }
    }

    @Test
    @DisplayName("stop безопасно работает, если start не вызывался")
    void testStopWithoutStart() {
        CurrencyRateService service =
                createServiceWithResponse(200, FRANKFURTER_JSON_USD_BASE);

        assertDoesNotThrow(service::stop);
    }
}
