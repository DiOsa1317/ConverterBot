package ru.urfu.converterbot.domain.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import ru.urfu.converterbot.domain.models.CustomConversion;

public interface CustomConversionRepository {
    /**
     * Сохраняет новый кастомный перевод.
     * Возвращает false, если перевод уже существует (нарушение UNIQUE-констрейнта)
     * или при ошибке SQL.
     *
     * @param conversion данные о кастомном переводе
     * @return true, если операция успешно выполнена
     */
    boolean save(CustomConversion conversion);

    /**
     * Ищет кастомный перевод пользователя.
     *
     * @param chatId ID чата
     * @param from исходная единица
     * @param to целевая единица
     * @return найденный перевод или Optional.empty() при отсутствии или ошибке
     */
    Optional<CustomConversion> findByChatIdFromAndAndTo(
            long chatId, long from, long to
    );

    /**
     * Возвращает все кастомные переводы пользователя.
     *
     * @param chatId ID чата
     * @return список кастомных переводов или пустой список при ошибке
     */
    List<CustomConversion> findAllOutgoing(long chatId);

    /**
     * Удаляет кастомный перевод пользователя.
     *
     * @param chatId ID чата
     * @param from исходная единица
     * @param to целевая единица
     * @return true, если перевод удалён
     */
    boolean deleteByChatIdAndFromAndTo(
            long chatId, long from, long to
    );

    /**
     * Обновляет курс кастомного перевода пользователя.
     * Возвращает false, если перевод не найден или при ошибке SQL.
     *
     * @param chatId ID чата
     * @param from исходная единица
     * @param to целевая единица
     * @param rate новый курс
     * @return true, если перевод обновлён
     */
    boolean updateCustomConversion(
            long chatId, long from, long to, BigDecimal rate
    );

    /**
     * Возвращает все названия кастомных единиц пользователя.
     *
     * @param chatId ID чата
     * @return список названий или пустой список при ошибке
     */
    List<String> findAllUnitNames(long chatId);
}
