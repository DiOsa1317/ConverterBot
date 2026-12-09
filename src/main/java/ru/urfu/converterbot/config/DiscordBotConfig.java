package ru.urfu.converterbot.config;

import java.io.IOException;
import java.util.Properties;

/**
 * Конфигурация Discord-бота.
 * <p>
 * Хранит токен, необходимый для запуска бота.
 * Значение читается из файла конфигурации один раз при создании объекта.
 */
public class DiscordBotConfig {

    /**
     * Токен авторизации Discord-бота.
     */
    private final String token;

    /**
     * Создаёт конфигурацию, читая параметры из указанного файла.
     *
     * @param fileName путь к файлу конфигурации
     * @throws IOException           если файл не удалось прочитать
     * @throws IllegalStateException если обязательный параметр отсутствует или пуст
     */
    public DiscordBotConfig(String fileName) throws IOException {
        var props = new PropertiesReader().read(fileName);
        this.token = require(fileName, props, "discord.token");
    }

    /**
     * Возвращает токен авторизации Discord-бота.
     *
     * @return токен бота
     */
    public String token() {
        return token;
    }

    /**
     * Возвращает значение обязательного параметра конфигурации.
     *
     * @param fileName имя файла для текста ошибки
     * @param props    загруженные свойства
     * @param key      ключ обязательного параметра
     * @return значение параметра
     * @throws IllegalStateException если параметр отсутствует или пуст
     */
    private String require(String fileName, Properties props, String key) {
        var value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "В файле " + fileName + " отсутствует параметр: " + key
            );
        }
        return value;
    }
}
