package ru.urfu.converterbot.domain.repository;

import ru.urfu.converterbot.domain.models.ConversionRate;

import java.util.List;
import java.util.Optional;

public interface ConversionRateRepository {

    /**
     * Поиск конверсии по кодам единиц измерения
     *
     * @param fromCode код единицы измерения, из которой конвертируем
     * @param toCode код единицы измерения, в которую конвертируем
     * @return конверсионный коеффициент
     */
    Optional<ConversionRate> findByCodes(String fromCode, String toCode);

    /**
     * Поиск всех конверсий
     *
     * @return список конверсий
     */
    List<ConversionRate> findAll();

    /**
     * Сохранение конверсии
     *
     * @param rate конверсия
     */
    boolean saveOrUpdate(ConversionRate rate);

    /**
     * Сохранение списка конверсий
     *
     * @param rates список конверсий
     */
    boolean saveAll(List<ConversionRate> rates);
}
