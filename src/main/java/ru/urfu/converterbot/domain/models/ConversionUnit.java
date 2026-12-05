package ru.urfu.converterbot.domain.models;

import java.util.List;

/** Модель данных для единицы конверсии */
public record ConversionUnit(
        long id,
        Long chatId,
        String code,
        String name,
        String category,
        List<String> aliases
) {
        public ConversionUnit {
                aliases = aliases == null ? List.of() : List.copyOf(aliases);
        }

        public boolean isCustom() {
                return chatId != null;
        }
}