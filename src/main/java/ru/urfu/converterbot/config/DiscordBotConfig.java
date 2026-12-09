package ru.urfu.converterbot.config;

import java.util.Properties;

public record DiscordBotConfig(String token) {

    public DiscordBotConfig(String fileName, Properties props) {
        this(require(fileName, props, "discord.token"));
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
