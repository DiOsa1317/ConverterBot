package ru.urfu.converterbot.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.repository.ConversionRateRepository;
import ru.urfu.converterbot.domain.repository.ConversionUnitRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public class CurrencyRateService {

    private static final String URL = "https://api.frankfurter.dev/v2/rates";

    private static final long REFRESH_PERIOD_HOURS = 6;
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    private final ConversionUnitRepository unitRepository;
    private final ConversionRateRepository rateRepository;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private ScheduledExecutorService scheduler;

    private volatile LocalDateTime lastUpdated;

    private final Logger logger = LoggerFactory.getLogger(CurrencyRateService.class);

    /**
     * Создаёт сервис обновления курсов валют.
     *
     * @param unitRepository хранилище единиц измерения
     * @param rateRepository хранилище коэффициентов конвертации
     */
    public CurrencyRateService(
            ConversionUnitRepository unitRepository,
            ConversionRateRepository rateRepository
    ) {
        this(unitRepository, rateRepository, HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .build());
    }

    /**
     * Создаёт сервис обновления курсов валют.
     *
     * @param unitRepository хранилище единиц измерения
     * @param rateRepository хранилище коэффициентов конвертации
     * @param httpClient HTTP-клиент для запросов к API
     */
    public CurrencyRateService(
            ConversionUnitRepository unitRepository,
            ConversionRateRepository rateRepository,
            HttpClient httpClient
    ) {
        this.unitRepository = unitRepository;
        this.rateRepository = rateRepository;
        this.httpClient = httpClient;
    }

    /**
     * Обновляет курсы валют в базе данных.
     *
     * @return true, если курсы успешно сохранены
     */
    public boolean updateRates() {
        try {
            List<ConversionUnit> currencies = findCurrencies();

            if (currencies.isEmpty()) {
                logger.warn("В базе данных не найдены валюты");
                return false;
            }

            List<String> currencyCodes = currencies.stream()
                    .map(ConversionUnit::code)
                    .toList();

            List<ConversionRate> rates = new ArrayList<>();

            for (ConversionUnit base : currencies) {
                try {
                    Map<String, BigDecimal> row =
                            fetchRatesForBase(base, currencyCodes);

                    for (var entry : row.entrySet()) {
                        rates.add(new ConversionRate(
                                base.code(),
                                entry.getKey(),
                                entry.getValue(),
                                BigDecimal.ZERO
                        ));
                    }
                } catch (Exception exception) {
                    logger.warn(
                            "Не удалось получить курсы для валюты {}",
                            base.code(),
                            exception
                    );
                }
            }

            if (rates.isEmpty()) {
                logger.error("Не удалось получить ни одного курса валют");
                return false;
            }

            if (!rateRepository.saveAll(rates)) {
                throw new IllegalStateException(
                        "Не удалось сохранить курсы валют в базе данных"
                );
            }

            lastUpdated = LocalDateTime.now();
            logger.info("Курсы валют обновлены: {}", lastUpdated);

            return true;
        } catch (Exception exception) {
            logger.error(
                    "Не удалось обновить курсы валют, используются прежние",
                    exception
            );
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
     * @param currencyCodes коды валют, хранящихся в базе данных
     * @return курсы валют относительно базовой
     */
    private Map<String, BigDecimal> fetchRatesForBase(
            ConversionUnit base,
            List<String> currencyCodes
    ) throws Exception {

        String targets = currencyCodes.stream()
                .filter(code -> !code.equals(base.code()))
                .collect(Collectors.joining(","));

        if (targets.isEmpty()) {
            return Map.of();
        }

        var uri = URI.create(URL + "?base=" + base.code() + "&quotes=" + targets);

        var request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(REQUEST_TIMEOUT)
                .GET()
                .build();

        var response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new IllegalStateException(
                    "Frankfurter API вернул HTTP " + response.statusCode()
            );
        }

        var ratesArray = objectMapper.readTree(response.body());
        Map<String, BigDecimal> result = new HashMap<>();

        for (var rateNode : ratesArray) {
            String quote = rateNode.get("quote").asText();

            if (!currencyCodes.contains(quote)) {
                continue;
            }

            BigDecimal value = rateNode.get("rate")
                    .decimalValue()
                    .setScale(10, RoundingMode.HALF_UP);

            result.put(quote, value);
        }

        return result;
    }

    /**
     * Возвращает валюты, зарегистрированные в базе данных.
     */
    private List<ConversionUnit> findCurrencies() {
        return unitRepository.findAll().stream()
                .filter(unit -> "CURRENCY".equalsIgnoreCase(unit.category()))
                .toList();
    }
}