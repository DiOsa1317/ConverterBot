package ru.urfu.converterbot.db;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.repository.ConversionRateRepository;
import ru.urfu.converterbot.domain.repository.ConversionUnitRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Инициализирует справочник стандартных единиц измерения
 * и коэффициенты конвертации в базе данных.
 *
 * <p>При запуске приложения добавляет отсутствующие единицы
 * и стандартные коэффициенты. Для валют существующие курсы
 * не перезаписываются, чтобы не затирать данные,
 * полученные от внешнего API.</p>
 */
public class StandardConversionDataInitializer {

    private static final int SCALE = 10;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    private final ConversionUnitRepository unitRepository;
    private final ConversionRateRepository rateRepository;

    /**
     * Создаёт инициализатор стандартных данных.
     *
     * @param unitRepository репозиторий единиц измерения
     * @param rateRepository репозиторий коэффициентов конвертации
     */
    public StandardConversionDataInitializer(
            ConversionUnitRepository unitRepository,
            ConversionRateRepository rateRepository
    ) {
        this.unitRepository = unitRepository;
        this.rateRepository = rateRepository;
    }

    /**
     * Выполняет инициализацию всех стандартных единиц
     * и коэффициентов конвертации.
     */
    public void initialize() {
        initializeUnits();
        initializeLengthRates();
        initializeWeightRates();
        initializeTemperatureRates();
        initializeCurrencyRates();
    }

    /**
     * Добавляет в базу отсутствующие стандартные единицы измерения.
     *
     * <p>Уже существующие единицы не изменяются.</p>
     */
    private void initializeUnits() {
        List<ConversionUnit> units = List.of(
                new ConversionUnit(0, "RUB", "Российский рубль", "CURRENCY"),
                new ConversionUnit(0, "EUR", "Евро", "CURRENCY"),
                new ConversionUnit(0, "USD", "Доллар США", "CURRENCY"),
                new ConversionUnit(0, "CNY", "Китайский юань", "CURRENCY"),
                new ConversionUnit(0, "KZT", "Казахстанский тенге", "CURRENCY"),

                new ConversionUnit(0, "m", "Метр", "LENGTH"),
                new ConversionUnit(0, "km", "Километр", "LENGTH"),
                new ConversionUnit(0, "mi", "Миля", "LENGTH"),
                new ConversionUnit(0, "cm", "Сантиметр", "LENGTH"),
                new ConversionUnit(0, "in", "Дюйм", "LENGTH"),

                new ConversionUnit(0, "kg", "Килограмм", "WEIGHT"),
                new ConversionUnit(0, "g", "Грамм", "WEIGHT"),
                new ConversionUnit(0, "t", "Тонна", "WEIGHT"),
                new ConversionUnit(0, "lb", "Фунт", "WEIGHT"),

                new ConversionUnit(0, "°C", "Градус Цельсия", "TEMPERATURE"),
                new ConversionUnit(0, "°F", "Градус Фаренгейта", "TEMPERATURE"),
                new ConversionUnit(0, "K", "Кельвин", "TEMPERATURE")
        );

        for (ConversionUnit unit : units) {
            if (unitRepository.findByCode(unit.code()).isEmpty()
                    && !unitRepository.save(unit)) {
                throw new IllegalStateException(
                        "Не удалось сохранить единицу: " + unit.code()
                );
            }
        }
    }

    /**
     * Инициализирует коэффициенты конвертации единиц длины.
     *
     * <p>Базовая единица — метр.</p>
     */
    private void initializeLengthRates() {
        Map<String, BigDecimal> factors = new LinkedHashMap<>();

        factors.put("m", bd("1"));
        factors.put("km", bd("1000"));
        factors.put("mi", bd("1609.344"));
        factors.put("cm", bd("0.01"));
        factors.put("in", bd("0.0254"));

        saveLinearRates(factors);
    }

    /**
     * Инициализирует коэффициенты конвертации единиц массы.
     *
     * <p>Базовая единица — килограмм.</p>
     */
    private void initializeWeightRates() {
        Map<String, BigDecimal> factors = new LinkedHashMap<>();

        factors.put("kg", bd("1"));
        factors.put("g", bd("0.001"));
        factors.put("t", bd("1000"));
        factors.put("lb", bd("0.45359237"));

        saveLinearRates(factors);
    }

    /**
     * Формирует коэффициенты для всех пар единиц,
     * представленных через общую базовую единицу.
     *
     * @param factors коэффициенты перевода каждой единицы
     *                в базовую единицу
     */
    private void saveLinearRates(Map<String, BigDecimal> factors) {
        List<ConversionRate> rates = new ArrayList<>();

        for (var from : factors.entrySet()) {
            for (var to : factors.entrySet()) {
                BigDecimal multiplier = from.getValue()
                        .divide(to.getValue(), SCALE, ROUNDING);

                rates.add(new ConversionRate(
                        from.getKey(),
                        to.getKey(),
                        multiplier,
                        BigDecimal.ZERO
                ));
            }
        }

        saveRates(rates);
    }

    /**
     * Инициализирует коэффициенты конвертации температур.
     *
     * <p>Для температур используются множитель и смещение,
     * поскольку преобразование не является обычным
     * умножением на коэффициент.</p>
     */
    private void initializeTemperatureRates() {
        List<ConversionRate> rates = List.of(
                rate("°C", "°C", "1", "0"),
                rate("°C", "°F", "1.8", "32"),
                rate("°C", "K", "1", "273.15"),

                rate("°F", "°C", "0.5555555556", "-17.7777777778"),
                rate("°F", "°F", "1", "0"),
                rate("°F", "K", "0.5555555556", "255.3722222222"),

                rate("K", "°C", "1", "-273.15"),
                rate("K", "°F", "1.8", "-459.67"),
                rate("K", "K", "1", "0")
        );

        saveRates(rates);
    }

    /**
     * Инициализирует начальные курсы валют.
     *
     * <p>Для каждой валютной пары проверяет наличие коэффициента
     * в базе. Добавляет только отсутствующие пары, не изменяя
     * существующие курсы, в том числе обновлённые через API.</p>
     */
    private void initializeCurrencyRates() {
        Map<String, BigDecimal> rubRates = new LinkedHashMap<>();

        rubRates.put("RUB", bd("1"));
        rubRates.put("USD", bd("84.3414"));
        rubRates.put("EUR", bd("95.8709"));
        rubRates.put("CNY", bd("12.5355"));
        rubRates.put("KZT", bd("1.91"));

        List<ConversionRate> missingRates = new ArrayList<>();

        for (var from : rubRates.entrySet()) {
            for (var to : rubRates.entrySet()) {
                if (rateRepository.findByCodes(from.getKey(), to.getKey()).isPresent()) {
                    continue;
                }

                BigDecimal multiplier = from.getValue()
                        .divide(to.getValue(), SCALE, ROUNDING);

                missingRates.add(new ConversionRate(
                        from.getKey(),
                        to.getKey(),
                        multiplier,
                        BigDecimal.ZERO
                ));
            }
        }

        if (!missingRates.isEmpty()) {
            saveRates(missingRates);
        }
    }

    /**
     * Сохраняет список коэффициентов конвертации.
     *
     * @param rates список коэффициентов
     * @throws IllegalStateException если сохранить коэффициенты не удалось
     */
    private void saveRates(List<ConversionRate> rates) {
        if (!rateRepository.saveAll(rates)) {
            throw new IllegalStateException(
                    "Не удалось сохранить коэффициенты конвертации"
            );
        }
    }

    /**
     * Создаёт коэффициент конвертации из строковых значений.
     *
     * @param from исходная единица
     * @param to целевая единица
     * @param multiplier множитель
     * @param offset смещение
     * @return коэффициент конвертации
     */
    private ConversionRate rate(
            String from,
            String to,
            String multiplier,
            String offset
    ) {
        return new ConversionRate(
                from,
                to,
                bd(multiplier),
                bd(offset)
        );
    }

    /**
     * Преобразует строковое представление числа в BigDecimal.
     *
     * @param value строковое значение числа
     * @return число в формате BigDecimal
     */
    private BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}
