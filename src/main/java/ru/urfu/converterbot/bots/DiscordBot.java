package ru.urfu.converterbot.bots;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.components.ActionRow;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;

import ru.urfu.converterbot.keyboard.models.BotReply;
import ru.urfu.converterbot.keyboard.renderers.DiscordKeyboardRenderer;
import ru.urfu.converterbot.keyboard.service.ActionProcessor;
import ru.urfu.converterbot.keyboard.service.TextProcessor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Основной класс бота для Discord.
 * Реализует прием сообщений и нажатий кнопок пользователя
 * и возвращение ему ответа.
 */
public class DiscordBot extends ListenerAdapter {

    /**
     * Максимальная длина текста сообщения Discord.
     */
    private static final int MAX_MESSAGE_LENGTH = 2000;

    /**
     * Префикс callback-данных для пагинации истории переводов.
     */
    private static final String HISTORY_PAGE_PREFIX = "HISTORY_PAGE:";

    /**
     * Логгер для записи событий при работе бота.
     */
    private static final Logger logger = LoggerFactory.getLogger(DiscordBot.class);

    private final String token;
    private final TextProcessor textProcessor;
    private final ActionProcessor actionProcessor;
    private final DiscordKeyboardRenderer keyboardRenderer;
    private JDA jda;

    /**
     * Создает новый экземпляр бота.
     *
     * @param token           токен авторизации бота
     * @param textProcessor   сервис для обработки текстового сообщения
     * @param actionProcessor сервис для обработки действия
     * @param keyboardRenderer конвертер KeyboardView в компоненты Discord
     */
    public DiscordBot(String token,
                      TextProcessor textProcessor,
                      ActionProcessor actionProcessor,
                      DiscordKeyboardRenderer keyboardRenderer) {
        this.token = token;
        this.textProcessor = textProcessor;
        this.actionProcessor = actionProcessor;
        this.keyboardRenderer = keyboardRenderer;
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) {
            return;
        }
        long chatId = event.getChannel().getIdLong();
        String text = event.getMessage().getContentRaw();
        send(event.getChannel(), textProcessor.handle(chatId, text));
    }

    @Override
    public void onButtonInteraction(ButtonInteractionEvent event) {
        long chatId = event.getChannel().getIdLong();
        String componentId = event.getComponentId();
        var reply = actionProcessor.handle(chatId, componentId);
        List<ActionRow> components = keyboardRenderer.render(reply.keyboard());

        if (componentId.startsWith(HISTORY_PAGE_PREFIX)) {
            var action = event.editMessage(limit(reply.text()));
            if (!components.isEmpty()) {
                action.setComponents(components);
            }
            action.queue();
        } else {
            var action = event.reply(limit(reply.text()));
            if (!components.isEmpty()) {
                action.setComponents(components);
            }
            action.queue();
        }
    }

    /**
     * Обрабатывает вызов слэш-команды.
     * <p>
     * Команда преобразуется в текст, понятный {@link TextProcessor},
     * после чего ответ отправляется новым сообщением.
     *
     * @param event событие вызова слэш-команды
     */
    @Override
    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        long chatId = event.getChannel().getIdLong();
        String text = slashCommandText(event);
        if (text == null) {
            event.reply("Неизвестная команда.").setEphemeral(true).queue();
            return;
        }
        var reply = textProcessor.handle(chatId, text);
        List<ActionRow> components = keyboardRenderer.render(reply.keyboard());
        var action = event.reply(limit(reply.text()));
        if (!components.isEmpty()) {
            action.setComponents(components);
        }
        action.queue();
    }

    /**
     * Преобразует слэш-команду в текстовый запрос для {@link TextProcessor}.
     *
     * @param event событие вызова слэш-команды
     * @return текст запроса или {@code null}, если команда неизвестна/некорректна
     */
    private static String slashCommandText(SlashCommandInteractionEvent event) {
        return switch (event.getName()) {
            case "start" -> "/start";
            case "help" -> "/help";
            case "menu" -> "/menu";
            case "history" -> "/history";
            case "currency" -> "/currency";
            case "temperature" -> "/temperature";
            case "weight" -> "/weight";
            case "length" -> "/length";
            case "convert" -> convertQuery(event);
            default -> null;
        };
    }

    /**
     * Формирует запрос конвертации из опций команды {@code /convert}.
     *
     * @param event событие вызова слэш-команды
     * @return запрос вида {@code "{число} {единица1} to {единица2}"}
     *         или {@code null}, если опции отсутствуют
     */
    private static String convertQuery(SlashCommandInteractionEvent event) {
        OptionMapping value = event.getOption("value");
        OptionMapping from = event.getOption("from");
        OptionMapping to = event.getOption("to");
        if (value == null || from == null || to == null) {
            return null;
        }
        return value.getAsString() + " " + from.getAsString() + " to " + to.getAsString();
    }

    /**
     * Отправляет ответ в канал новым сообщением.
     *
     * @param channel канал для отправки
     * @param reply   ответ бота
     */
    private void send(MessageChannel channel, BotReply reply) {
        List<ActionRow> components = keyboardRenderer.render(reply.keyboard());
        MessageCreateAction action = channel.sendMessage(limit(reply.text()));
        if (!components.isEmpty()) {
            action.setComponents(components);
        }
        action.queue();
    }

    /**
     * Обрезает текст до допустимой длины сообщения Discord.
     *
     * @param text исходный текст
     * @return текст, помещающийся в лимит Discord
     */
    private static String limit(String text) {
        if (text.length() <= MAX_MESSAGE_LENGTH) {
            return text;
        }
        return text.substring(0, MAX_MESSAGE_LENGTH - 1) + "…";
    }

    /**
     * Инициализирует и регистрирует Discord-бота.
     *
     * @throws InterruptedException если ожидание готовности бота было прервано
     */
    public void start() throws InterruptedException {
        jda = JDABuilder.createDefault(token)
                .enableIntents(GatewayIntent.MESSAGE_CONTENT)
                .addEventListeners(this)
                .build();
        jda.awaitReady();
        registerSlashCommands();
        logger.info("Discord-бот '{}' успешно подключен.", jda.getSelfUser().getName());
    }

    /**
     * Регистрирует глобальные слэш-команды бота.
     */
    private void registerSlashCommands() {
        jda.updateCommands()
                .addCommands(
                        Commands.slash("start", "Запустить бота"),
                        Commands.slash("help", "Помощь"),
                        Commands.slash("menu", "Главное меню"),
                        Commands.slash("history", "История конвертаций"),
                        Commands.slash("currency", "Курсы валют"),
                        Commands.slash("temperature", "Температура"),
                        Commands.slash("weight", "Вес"),
                        Commands.slash("length", "Длина"),
                        Commands.slash("convert", "Конвертировать")
                                .addOption(OptionType.STRING, "value", "Число", true)
                                .addOption(OptionType.STRING, "from", "Исходная единица", true)
                                .addOption(OptionType.STRING, "to", "Целевая единица", true)
                )
                .queue();
    }
}
