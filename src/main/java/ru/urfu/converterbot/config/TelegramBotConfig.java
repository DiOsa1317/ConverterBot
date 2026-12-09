package ru.urfu.converterbot.config;

import java.io.IOException;
import java.util.Properties;

/**
 * Конфигурация Telegram-бота.
 * <p>
 * Хранит параметры, необходимые для запуска бота: токен и имя пользователя.
 * Значения читаются из файла конфигурации один раз при создании объекта.
 */
public class TelegramBotConfig {

    /**
     * Токен авторизации Telegram-бота.
     */
    private final String token;

    /**
     * Имя пользователя Telegram-бота.
     */
    private final String username;

    /**
     * Создаёт конфигурацию, читая параметры из указанного файла.
     *
     * @param fileName путь к файлу конфигурации
     * @throws IOException           если файл не удалось прочитать
     * @throws IllegalStateException если обязательный параметр отсутствует или пуст
     */
    public TelegramBotConfig(String fileName) throws IOException {
        var props = new PropertiesReader().read(fileName);
        this.token = require(fileName, props, "bot.token");
        this.username = require(fileName, props, "bot.username");
    }

    /**
     * Возвращает токен авторизации Telegram-бота.
     *
     * @return токен бота
     */
    public String token() {
        return token;
    }

    /**
     * Возвращает имя пользователя Telegram-бота.
     *
     * @return имя пользователя бота
     */
    public String username() {
        return username;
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
