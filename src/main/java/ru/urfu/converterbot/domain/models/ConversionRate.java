package ru.urfu.converterbot.domain.models;

import java.math.BigDecimal;

/**
 * Модель данных для хранения информации о конверсии.
 */
public record ConversionRate(
        String fromCode,
        String toCode,
        BigDecimal multiplier,
        BigDecimal offsetValue
) {}