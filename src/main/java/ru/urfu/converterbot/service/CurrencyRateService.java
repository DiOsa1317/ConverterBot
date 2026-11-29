package ru.urfu.converterbot.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.domain.repository.ConversionRateRepository;
import ru.urfu.converterbot.service.models.CurrencyType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Сервис получения и обновления курсов валют через Frankfurter API.
 */
public class CurrencyRateService {

    private static final String URL = "https://api.frankfurter.dev/v2/rates";

    private static final long REFRESH_PERIOD_HOURS = 6;
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    private final ConversionRateRepository rateRepository;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private ScheduledExecutorService scheduler;

    private volatile LocalDateTime lastUpdated;

    private final Logger logger = LoggerFactory.getLogger(CurrencyRateService.class);

    /**
     * Создаёт сервис обновления курсов валют.
     *
     * @param currencyData хранилище курсов
     */
    public CurrencyRateService(ConversionRateRepository rateRepository) {
        this.rateRepository = rateRepository;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .build();
    }

    /**
     * Создаёт сервис обновления курсов валют.
     *
     * @param currencyData хранилище курсов
     * @param httpClient клиент, запрашивающий данные
     */
    public CurrencyRateService(
            ConversionRateRepository rateRepository,
            HttpClient httpClient) {
        this.rateRepository = rateRepository;
        this.httpClient = httpClient;
    }

    /**
     * Обновляет курсы валют в базе данных.
     */
    public boolean updateRates() {
        try {
            var matrix =
                    new EnumMap<CurrencyType, Map<CurrencyType, BigDecimal>>(
                            CurrencyType.class);

            for (var base : CurrencyType.values()) {
                matrix.put(base, fetchRatesForBase(base));
            }

            var rates = new ArrayList<ConversionRate>();

            for (var entry : matrix.entrySet()) {
                var from = entry.getKey();

                for (var rateEntry : entry.getValue().entrySet()) {
                    var to = rateEntry.getKey();

                    rates.add(new ConversionRate(
                            from.getCode(),
                            to.getCode(),
                            rateEntry.getValue(),
                            BigDecimal.ZERO
                    ));
                }
            }

            if (!rateRepository.saveAll(rates)) {
                throw new IllegalStateException(
                        "Не удалось сохранить курсы валют в базе данных");
            }

            lastUpdated = LocalDateTime.now();
            logger.info("Курсы валют обновлены: {}", lastUpdated);
            return true;
        } catch (Exception exception) {
            logger.error("Не удалось обновить курсы валют, используются прежние", exception);
            return false;
        }
    }

    /**
     * Возвращает время последнего успешного обновления.
     */
    public LocalDateTime lastUpdated() {
        return lastUpdated;
    }

    /**
     * Запускает обновление курсов валют.
     */
    public void start() {
        updateRates();

        scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            var thread = new Thread(runnable, "currency-rate-updater");
            thread.setDaemon(true);
            return thread;
        });

        scheduler.scheduleAtFixedRate(
                this::updateRates,
                REFRESH_PERIOD_HOURS,
                REFRESH_PERIOD_HOURS,
                TimeUnit.HOURS
        );
    }

    /**
     * Останавливает обновление курсов валют.
     */
    public void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }

    /**
     * Загружает курсы для базовой валюты из Frankfurter API.
     *
     * @param base базовая валюта
     * @return курсы валют относительно базовой
     */
    private Map<CurrencyType, BigDecimal> fetchRatesForBase(CurrencyType base) throws Exception {
        var targets = Stream.of(CurrencyType.values())
                .filter(t -> t != base)
                .map(Enum::name)
                .collect(Collectors.joining(","));
        var uri = URI.create(URL + "?base=" + base.name() + "&quotes=" + targets);
        var request = HttpRequest.newBuilder().uri(uri).timeout(REQUEST_TIMEOUT).GET().build();
        var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Frankfurter API вернул HTTP " + response.statusCode());
        }
        var ratesArray = objectMapper.readTree(response.body());
        var row = new EnumMap<CurrencyType, BigDecimal>(CurrencyType.class);
        row.put(base, BigDecimal.ONE);
        for (var rateNode : ratesArray) {
            var quote = rateNode.get("quote").asText();
            var type = CurrencyType.valueOf(quote);
            var value = rateNode.get("rate").decimalValue();
            row.put(type, value.setScale(10, RoundingMode.HALF_UP));
        }
        return row;
    }
}