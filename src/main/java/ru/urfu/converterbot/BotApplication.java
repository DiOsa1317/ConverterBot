package ru.urfu.converterbot;

import ru.urfu.converterbot.bots.DiscordBot;
import ru.urfu.converterbot.bots.TelegramBot;
import ru.urfu.converterbot.config.DiscordBotConfig;
import ru.urfu.converterbot.config.TelegramBotConfig;
import ru.urfu.converterbot.db.DatabaseConfig;
import ru.urfu.converterbot.keyboard.renderers.DiscordKeyboardRenderer;
import ru.urfu.converterbot.keyboard.renderers.TelegramKeyboardRenderer;

import com.sun.net.httpserver.HttpServer;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class BotApplication {

    private static final Logger logger =
            LoggerFactory.getLogger(BotApplication.class);

    /**
     * Главный метод приложения. Запускает процесс инициализации и регистрации бота.
     *
     * @param args аргументы командной строки (в текущей реализации не используются)
     */
    public static void main(String[] args) {
        try {
            int port = Integer.parseInt(
                    System.getenv().getOrDefault("PORT", "10000")
            );

            HttpServer server = HttpServer.create(
                    new InetSocketAddress("0.0.0.0", port), 0
            );

            server.createContext("/", exchange -> {
                byte[] response =
                        "ConverterBot is running".getBytes(StandardCharsets.UTF_8);

                exchange.getResponseHeaders().set(
                        "Content-Type", "text/plain; charset=UTF-8"
                );
                exchange.sendResponseHeaders(200, response.length);

                try (var output = exchange.getResponseBody()) {
                    output.write(response);
                }
            });

            server.start();
            logger.info("HTTP-сервер запущен на порту {}", port);

            var telegramConfig =
                    new TelegramBotConfig("config/telegram.properties");
            var discordConfig =
                    new DiscordBotConfig("config/discord.properties");
            var dbConfig =
                    new DatabaseConfig("config/database.properties");

            logger.info("Конфигурация успешно загружена");
            var context = new BotApplicationContext(dbConfig);
            context.start();

            var botLogic = new BotLogic(
                    context.textProcessor,
                    context.actionProcessor
            );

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
}
