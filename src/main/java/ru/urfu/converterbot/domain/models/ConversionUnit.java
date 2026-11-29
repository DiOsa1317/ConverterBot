package ru.urfu.converterbot.domain.models;

/** Модель данных для единицы конверсии */
public record ConversionUnit(
        long id,
        String code,
        String name,
        String category
) {}