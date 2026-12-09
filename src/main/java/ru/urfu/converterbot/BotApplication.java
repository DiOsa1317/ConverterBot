package ru.urfu.converterbot;

import ru.urfu.converterbot.bots.DiscordBot;
import ru.urfu.converterbot.bots.TelegramBot;
import ru.urfu.converterbot.config.DiscordBotConfig;
import ru.urfu.converterbot.config.PropertiesReader;
import ru.urfu.converterbot.config.TelegramBotConfig;
import ru.urfu.converterbot.db.DatabaseConfig;
import ru.urfu.converterbot.keyboard.renderers.DiscordKeyboardRenderer;
import ru.urfu.converterbot.keyboard.renderers.TelegramKeyboardRenderer;

import java.util.Properties;

import org.slf4j.LoggerFactory;
import org.slf4j.Logger;

/**
 * Точка входа в приложение TelegramBot.
 * Отвечает за загрузку конфигурации, создание логики бота
 * и его регистрацию в Telegram API через механизм Long Polling.
 */
public class BotApplication {

    /**
     * Логгер для записи событий запуска приложения.
     */
    private static final Logger logger = LoggerFactory.getLogger(BotApplication.class);

    /**
     * Главный метод приложения. Запускает процесс инициализации и регистрации бота.
     *
     * @param args аргументы командной строки (в текущей реализации не используются)
     */
    public static void main(String[] args) {
        try {
            var reader = new PropertiesReader();
            var telegramConfig = new TelegramBotConfig(
                    "config/telegram.properties",
                    reader.read("config/telegram.properties"));
            var discordConfig = new DiscordBotConfig(
                    "config/discord.properties",
                    reader.read("config/discord.properties"));
            var dbProperties = reader.read("config/database.properties");
            logger.info("Конфигурация успешно загружена");

            var dbConfig = new DatabaseConfig(
                    require(dbProperties, "config/database.properties", "db.url"),
                    require(dbProperties, "config/database.properties", "db.user"),
                    dbProperties.getProperty("db.password", "")
            );
            var context = new BotApplicationContext(dbConfig);
            context.start();
            var botLogic = new BotLogic(context.textProcessor, context.actionProcessor);

            var telegramBot = new TelegramBot(
                    telegramConfig.token(),
                    telegramConfig.username(),
                    botLogic.getTextProcessor(),
                    botLogic.getActionProcessor(),
                    new TelegramKeyboardRenderer()
            );
            telegramBot.start();

            var discordBot = new DiscordBot(
                    discordConfig.token(),
                    botLogic.getTextProcessor(),
                    botLogic.getActionProcessor(),
                    new DiscordKeyboardRenderer()
            );
            discordBot.start();
        } catch (Exception e) {
            logger.error("Ошибка при запуске", e);
            System.exit(1);
        }
    }

    /**
     * Возвращает значение обязательного параметра конфигурации.
     *
     * @param props    загруженные свойства
     * @param fileName имя файла конфигурации (для сообщения об ошибке)
     * @param key      ключ обязательного параметра
     * @return значение параметра
     * @throws IllegalStateException если параметр отсутствует или пуст
     */
    private static String require(Properties props, String fileName, String key) {
        var value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "В файле " + fileName + " отсутствует параметр: " + key
            );
        }
        return value;
    }
}
