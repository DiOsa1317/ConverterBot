package ru.urfu.converterbot.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Properties;

/** Читатель свойств из .properties-файлов */
public class PropertiesReader {

    /**
     * Читает конфигурацию из указанного файла.
     *
     * @param fileName путь к файлу свойств
     * @return загруженные свойства
     * @throws IOException если файл не найден или не удалось прочитать
     */
    public Properties read(String fileName) throws IOException {
        var properties = new Properties();
        try (InputStream input = new FileInputStream(fileName)) {
            properties.load(input);
        } catch (IOException e) {
        }

        Map<String, String> env = System.getenv();

        override(properties, env, "bot.token", "BOT_TOKEN");
        override(properties, env, "bot.username", "BOT_USERNAME");
        override(properties, env, "discord.token", "DISCORD_TOKEN");
        override(properties, env, "db.url", "DB_URL");
        override(properties, env, "db.user", "DB_USER");
        override(properties, env, "db.password", "DB_PASSWORD");

        return properties;
    }

    private void override(
            Properties properties,
            Map<String, String> env,
            String property,
            String variable
    ) {
        String value = env.get(variable);
        if (value != null && !value.isBlank()) {
            properties.setProperty(property, value);
        }
    }
}