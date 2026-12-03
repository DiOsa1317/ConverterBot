package ru.urfu.converterbot;

import org.jetbrains.annotations.NotNull;
import ru.urfu.converterbot.bots.TelegramBot;
import ru.urfu.converterbot.db.DatabaseConnection;
import ru.urfu.converterbot.keyboard.renderers.TelegramKeyboardRenderer;
import ru.urfu.converterbot.keyboard.service.ActionProcessor;
import ru.urfu.converterbot.keyboard.service.TextProcessor;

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
     * Создаёт логику бота из готовых процессоров.
     *
     * @param textProcessor текстовый процессор
     * @param actionProcessor процессор нажатий кнопок
     * @return логика бота
     */
    public static BotLogic createBotLogic(TextProcessor textProcessor,
                                          ActionProcessor actionProcessor) {
        return new BotLogic(textProcessor, actionProcessor);
    }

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

            var dbConnection = new DatabaseConnection();
            var context = new BotApplicationContext(dbConnection);
            var botLogic = createBotLogic(context.textProcessor, context.actionProcessor);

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
