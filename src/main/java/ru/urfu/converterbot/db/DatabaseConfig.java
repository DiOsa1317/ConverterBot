package ru.urfu.converterbot.db;

import ru.urfu.converterbot.config.PropertiesReader;

import java.io.IOException;
import java.util.Properties;

/**
 * Параметры подключения к встроенной БД H2.
 * <p>
 * Хранит URL, пользователя и пароль для установления соединения.
 * Значения читаются из файла {@code config/database.properties}.
 */
public class DatabaseConfig {

    /**
     * JDBC-URL базы данных.
     */
    public final String jdbcUrl;

    /**
     * Имя пользователя БД.
     */
    public final String jdbcUser;

    /**
     * Пароль пользователя БД. Может быть пустым.
     */
    public final String jdbcPassword;

    /**
     * Создаёт конфигурацию, читая параметры из указанного файла.
     *
     * @param fileName путь к файлу конфигурации
     * @throws IOException           если файл не удалось прочитать
     * @throws IllegalStateException если {@code db.url} или {@code db.user} отсутствуют
     */
    public DatabaseConfig(String fileName) throws IOException {
        this(fileName, new PropertiesReader().read(fileName));
    }

    /**
     * Создаёт конфигурацию из готовых свойств.
     * <p>
     * Используется, в частности, в тестах с in-memory базой, когда читать файл не требуется.
     *
     * @param fileName имя файла для текста ошибки
     * @param props    загруженные свойства
     * @throws IllegalStateException если {@code db.url} или {@code db.user} отсутствуют
     */
    public DatabaseConfig(String fileName, Properties props) {
        this.jdbcUrl = require(fileName, props, "db.url");
        this.jdbcUser = require(fileName, props, "db.user");
        this.jdbcPassword = props.getProperty("db.password", "");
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
