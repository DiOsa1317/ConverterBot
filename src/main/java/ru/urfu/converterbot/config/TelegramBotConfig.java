package ru.urfu.converterbot.config;

import java.util.Properties;

public record TelegramBotConfig(String token, String username) {

    public TelegramBotConfig(String fileName, Properties props) {
        this(
                require(fileName, props, "bot.token"),
                require(fileName, props, "bot.username")
        );
    }

    private static String require(String fileName, Properties props, String key) {
        var value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "В файле " + fileName + " отсутствует параметр: " + key
            );
        }
        return value;
    }
}
