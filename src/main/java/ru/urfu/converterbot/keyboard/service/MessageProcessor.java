package ru.urfu.converterbot.keyboard.service;

import org.jetbrains.annotations.Nullable;

import ru.urfu.converterbot.keyboard.models.BotReply;
import ru.urfu.converterbot.keyboard.models.ChatContext;

/**
 * Определяет общий интерфейс обработки входных данных пользователя.
 */
public interface MessageProcessor {

     /**
     * Обрабатывает входные данные и формирует ответ.
     *
     * @param chatId идентификатор чата
     * @param text текст сообщения или данные действия
     * @return ответ бота
     */
    BotReply handle(long chatId, @Nullable String text);

    /** Возвращает ответ для пользователя и перемещает на следующий этап
     * @param chatId - id чата
     * @param next - следующий контекст чата
     * @return ответ бота
     * */
    BotReply moveTo(long chatId, ChatContext next);

    /** Подбирает ответ для пользователя в зависимости от контекста
     * @param context - следующий контекст чата
     * @return ответ бота
     * */
    BotReply replyFor(long chatId, ChatContext context);

    /** Подбирает строковую часть ответа для пользователя в зависимости от контекста
     * @param context - следующий контекст чата
     * @return строковая часть ответа
     * */
    String promptFor(ChatContext context);

    /**
     * Формирует страницу истории конвертаций.
     *
     * @param chatId идентификатор чата
     * @param page номер страницы, начиная с нуля
     * @return сообщение с историей и клавиатурой
     */
    BotReply showHistoryPage(long chatId, int page);
}
