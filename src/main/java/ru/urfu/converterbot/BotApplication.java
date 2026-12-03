package ru.urfu.converterbot;

import ru.urfu.converterbot.bots.TelegramBot;
import ru.urfu.converterbot.db.DatabaseConfig;
import ru.urfu.converterbot.keyboard.renderers.TelegramKeyboardRenderer;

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
            var configuration = new BotConfiguration("config.properties",
                    "bot.token", "bot.username");
            var config = configuration.loadConfiguration();
            logger.info("Конфигурация успешно загружена");

            var dbConnection = new DatabaseConfig();
            var context = new BotApplicationContext(dbConnection);
            context.start();
            var botLogic = new BotLogic(context.textProcessor, context.actionProcessor);

            var keyBotToken = config.getProperty(configuration.keyBotToken());
            var keyBotUsername = config.getProperty(configuration.keyBotUsername());
            var telegramBot = new TelegramBot(
                    keyBotToken,
                    keyBotUsername,
                    botLogic.getTextProcessor(),
                    botLogic.getActionProcessor(),
                    new TelegramKeyboardRenderer()
            );
            telegramBot.start();
        } catch (Exception e) {
            logger.error("Ошибка при запуске", e);
            System.exit(1);
        }
    }
}
