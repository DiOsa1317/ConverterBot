package ru.urfu.converterbot.bots;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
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
        logger.info("Discord-бот '{}' успешно подключен.", jda.getSelfUser().getName());
    }
}
