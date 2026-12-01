package ru.urfu.converterbot.domain.models;

import java.math.BigDecimal;

/**Данные о кастомном переводе*/
public record CustomConversion(
        long fromUnitId,
        long toUnitId,
        BigDecimal rate,
        long chatId
) {}
