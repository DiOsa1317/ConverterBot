package ru.urfu.converterbot.domain.repository;

import ru.urfu.converterbot.domain.models.ConversionUnit;

import java.util.List;
import java.util.Optional;

public interface ConversionUnitRepository {

    /**
     * Поиск единицы измерения по коду.
     *
     * @param code код единицы измерения
     * @return единица измерения, если найдена
     */
    Optional<ConversionUnit> findByCode(String code);

    /**
     * Получение всех единиц измерения.
     *
     * @return список единиц измерения
     */
    List<ConversionUnit> findAll();

    /**
     * Сохранение единицы измерения.
     *
     * @param unit единица измерения
     * @return true, если единица измерения сохранена успешно
     */
    boolean save(ConversionUnit unit);
}