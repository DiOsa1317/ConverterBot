package ru.urfu.converterbot.service.converters;

import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.models.CustomConversion;
import ru.urfu.converterbot.service.exceptions.InvalidUserInputException;
import ru.urfu.converterbot.service.models.fakeClasses.FakeCustomConversionRepository;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionUnitRepository;
import ru.urfu.converterbot.service.models.fakeClasses.FakeConversionRateRepository;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Тесты для CustomConverter.
 */
public class CustomConverterTest {

    /*
     * Проверяет, что конвертер конвертирует пользовательские единицы напрямую.
     */
    @Test
    @DisplayName("Конвертирует пользовательские единицы напрямую")
    void shouldConvertCustomUnitsDirectly() {
        var conversionRepo = new FakeCustomConversionRepository();
        var unitRepository = new FakeConversionUnitRepository();
        var rateRepository = new FakeConversionRateRepository();

        var cookieUnit = new ConversionUnit(1L, 1L, "c1_cookie", "cookie", "CUSTOM", List.of());
        var calorieUnit = new ConversionUnit(2L, 1L, "c1_calorie", "calorie", "CUSTOM", List.of());
        unitRepository.save(cookieUnit);
        unitRepository.save(calorieUnit);

        conversionRepo.save(new CustomConversion(
                cookieUnit.id(), calorieUnit.id(), new BigDecimal("2"), 1L
        ));

        var currencyConverter = new CurrencyConverter(rateRepository, () -> null, unitRepository);

        var converter = new CustomConverter(conversionRepo, currencyConverter);

        var result = converter.convert(
                new BigDecimal("5"),
                cookieUnit,
                calorieUnit
        );

        assertEquals(0, new BigDecimal("10.0000000000").compareTo(result));
    }

    /*
     * Проверяет, что конвертер конвертирует пользовательские единицы в обратном направлении.
     */
    @Test
    @DisplayName("Конвертирует пользовательские единицы в обратном направлении")
    void shouldConvertCustomUnitsInReverse() {
        var conversionRepo = new FakeCustomConversionRepository();
        var unitRepository = new FakeConversionUnitRepository();
        var rateRepository = new FakeConversionRateRepository();

        var cookieUnit = new ConversionUnit(1L, 1L, "c1_cookie", "cookie", "CUSTOM", List.of());
        var calorieUnit = new ConversionUnit(2L, 1L, "c1_calorie", "calorie", "CUSTOM", List.of());
        unitRepository.save(cookieUnit);
        unitRepository.save(calorieUnit);

        conversionRepo.save(new CustomConversion(
                cookieUnit.id(), calorieUnit.id(), new BigDecimal("2"), 1L
        ));
        
        var currencyConverter = new CurrencyConverter(rateRepository, () -> null, unitRepository);

        var converter = new CustomConverter(conversionRepo, currencyConverter);
        var result = converter.convert(
                new BigDecimal("10"),
                calorieUnit,
                cookieUnit
        );

        assertEquals(0, new BigDecimal("5.0000000000").compareTo(result));
    }

    /*
     * Проверяет, что конвертер не использует пользовательский курс другого чата.
     */
    @Test
    @DisplayName("Не использует пользовательский курс другого чата")
    void shouldNotUseCustomRateFromAnotherChat() {
        var converter = getCustomConverter();

        // Единицы из другого чата (chatId=2)
        var cookieUnit2 = new ConversionUnit(3L, 2L, "c1_cookie", "cookie", "CUSTOM", List.of());
        var calorieUnit2 = new ConversionUnit(4L, 2L, "c1_calorie", "calorie", "CUSTOM", List.of());

        assertThrows(
                InvalidUserInputException.class,
                () -> converter.convert(
                        new BigDecimal("5"),
                        cookieUnit2,
                        calorieUnit2
                )
        );
    }

    private static @NotNull CustomConverter getCustomConverter() {
        var conversionRepo = new FakeCustomConversionRepository();
        var unitRepository = new FakeConversionUnitRepository();
        var rateRepository = new FakeConversionRateRepository();

        var cookieUnit = new ConversionUnit(1L, 1L, "c1_cookie", "cookie", "CUSTOM", List.of());
        var calorieUnit = new ConversionUnit(2L, 1L, "c1_calorie", "calorie", "CUSTOM", List.of());
        unitRepository.save(cookieUnit);
        unitRepository.save(calorieUnit);

        var currencyConverter = new CurrencyConverter(rateRepository, () -> null, unitRepository);
        conversionRepo.save(new CustomConversion(
                cookieUnit.id(), calorieUnit.id(), new BigDecimal("2"), 1L
        ));

        return new CustomConverter(conversionRepo, currencyConverter);
    }

    /*
     * Проверяет, что конвертер выбрасывает ошибку, если пользовательский курс не найден.
     */
    @Test
    @DisplayName("Выбрасывает ошибку, если пользовательский курс не найден")
    void shouldThrowExceptionWhenCustomRateNotFound() {
        var conversionRepo = new FakeCustomConversionRepository();
        var unitRepository = new FakeConversionUnitRepository();
        var rateRepository = new FakeConversionRateRepository();

        var cookieUnit = new ConversionUnit(1L, 1L, "c1_cookie", "cookie", "CUSTOM", List.of());
        var calorieUnit = new ConversionUnit(2L, 1L, "c1_calorie", "calorie", "CUSTOM", List.of());
        unitRepository.save(cookieUnit);
        unitRepository.save(calorieUnit);

        var currencyConverter = new CurrencyConverter(rateRepository, () -> null, unitRepository);
        var converter = new CustomConverter(conversionRepo, currencyConverter);

        assertThrows(
                InvalidUserInputException.class,
                () -> converter.convert(
                        new BigDecimal("5"),
                        cookieUnit,
                        calorieUnit
                )
        );
    }
}
