package ru.urfu.converterbot;

import org.jetbrains.annotations.NotNull;
import ru.urfu.converterbot.bots.TelegramBot;

import ru.urfu.converterbot.db.DatabaseConnection;
import ru.urfu.converterbot.db.DatabaseInitializer;
import ru.urfu.converterbot.db.repository.ConversionHistoryRepositoryImpl;
import ru.urfu.converterbot.db.repository.CustomConversionRepositoryImpl;
import ru.urfu.converterbot.db.repository.ConversionUnitRepositoryImpl;
import ru.urfu.converterbot.db.repository.ConversionRateRepositoryImpl;
import ru.urfu.converterbot.domain.repository.ConversionHistoryRepository;
import ru.urfu.converterbot.domain.repository.CustomConversionRepository;
import ru.urfu.converterbot.domain.repository.ConversionRateRepository;
import ru.urfu.converterbot.domain.repository.ConversionUnitRepository;
import ru.urfu.converterbot.db.StandardConversionDataInitializer;

import ru.urfu.converterbot.keyboard.KeyboardFactory;
import ru.urfu.converterbot.keyboard.renderers.TelegramKeyboardRenderer;
import ru.urfu.converterbot.keyboard.service.ConversionStateService;
import ru.urfu.converterbot.keyboard.service.TextProcessor;
import ru.urfu.converterbot.keyboard.service.ActionProcessor;

import ru.urfu.converterbot.service.*;
import ru.urfu.converterbot.service.converters.CurrencyConverter;
import ru.urfu.converterbot.service.converters.CustomConverter;
import ru.urfu.converterbot.service.converters.LengthConverter;
import ru.urfu.converterbot.service.converters.TemperatureConverter;
import ru.urfu.converterbot.service.converters.WeightConverter;

import org.slf4j.LoggerFactory;
import org.slf4j.Logger;

/**
 * Точка входа в приложение TelegramBot.
 * Отвечает за загрузку конфигурации из локального файла,
 * создание экземпляра бота и его регистрацию в Telegram API
 * через механизм Long Polling.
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
    void main(String[] args) {
        try {
            var configuration = new BotConfiguration("config.properties",
                    "bot.token", "bot.username");
            var config = configuration.loadConfiguration();
            logger.info("Конфигурация успешно загружена");

            var botMessageFormatter = new BotMessageFormatter();
            var dbConnection = new DatabaseConnection();
            var dbInitializer =
                    new DatabaseInitializer(dbConnection);
            dbInitializer.initSchema();
            var unitRepository =
                    new ConversionUnitRepositoryImpl(dbConnection);

            var rateRepository =
                    new ConversionRateRepositoryImpl(dbConnection);

            var standardDataInitializer =
                    new StandardConversionDataInitializer(dbConnection);

            if (unitRepository.isEmpty()) {
                standardDataInitializer.initialize();
                logger.info("Стандартные данные инициализированы");
            } else {
                logger.info("Таблицы уже заполнены, инициализация пропущена");
            }

            var customConversionRepository = new CustomConversionRepositoryImpl(dbConnection);
            var historyRepository = new ConversionHistoryRepositoryImpl(dbConnection);
            var customConverter = new CustomConverter(customConversionRepository);
            var botService = getBotService(
                        botMessageFormatter, 
                        customConversionRepository, 
                        historyRepository, 
                        rateRepository,
                        unitRepository,
                        customConverter
                );

            var keyBotToken = config.getProperty(configuration.keyBotToken());
            var keyBotUsername = config.getProperty(configuration.keyBotUsername());
            var stateService = new ConversionStateService();
            var keyboardFactory = new KeyboardFactory(unitRepository);
            var renderer = new TelegramKeyboardRenderer();
            var conversionDataService = new ConversionDataService(customConversionRepository, historyRepository, unitRepository);
            var textProcessor = new TextProcessor(stateService, keyboardFactory, botService,
                    botMessageFormatter, conversionDataService, customConverter);
            var actionProcessor = new ActionProcessor(stateService, keyboardFactory, botService, conversionDataService);
            var telegramBot = new TelegramBot(keyBotToken, keyBotUsername, textProcessor, actionProcessor, renderer);
            telegramBot.start();
        } catch (Exception e) {
            logger.error("Ошибка при запуске", e);
            System.exit(1);
        }
    }

    /**
     * Создает экземпляр BotService
     *
     * @param messageFormatter хранитель информационных сообщений
     * @param customConversionRepository отвечает за доступ к кастомным переводам
     * @param historyRepository источник информации о переводах
     */
    private @NotNull BotService getBotService(MessageFormatter messageFormatter,
                                              CustomConversionRepository customConversionRepository,
                                              ConversionHistoryRepository historyRepository,
                                              ConversionRateRepository rateRepository,
                                              ConversionUnitRepository unitRepository,
                                              CustomConverter customConverter) {
        var parser = new ClientInputParser(unitRepository);
        var currencyRateService = new CurrencyRateService(unitRepository, rateRepository);
        var lengthConverter = new LengthConverter(rateRepository, unitRepository);
        var weightConverter = new WeightConverter(rateRepository, unitRepository);
        var currencyConverter = new CurrencyConverter(
                rateRepository,
                currencyRateService::lastUpdated,
                unitRepository
        );
        var temperatureConverter = new TemperatureConverter(rateRepository, unitRepository);
        currencyRateService.start();

        return new BotService(
                currencyConverter,
                lengthConverter,
                weightConverter,
                temperatureConverter,
                customConverter,
                parser,
                messageFormatter,
                historyRepository);
    }
}