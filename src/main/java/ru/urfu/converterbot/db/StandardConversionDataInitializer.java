package ru.urfu.converterbot.db;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

/**
 * Инициализирует стандартные единицы измерения
 * и коэффициенты конвертации из SQL-файла.
 */
public class StandardConversionDataInitializer {

    private static final Logger logger =
            LoggerFactory.getLogger(StandardConversionDataInitializer.class);

    private static final String DATA_FILE =
            "/db/standard_conversion_data.sql";

    private final DatabaseConnection dbConnection;

    /**
     * Создаёт инициализатор стандартных данных.
     *
     * @param dbConnection подключение к базе данных
     */
    public StandardConversionDataInitializer(DatabaseConnection dbConnection) {
        this.dbConnection = dbConnection;
    }

    /**
     * Загружает и выполняет SQL-файл со стандартными данными.
     *
     * @throws IllegalStateException если инициализация завершилась ошибкой
     */
    public void initialize() {
        String sql = loadSqlFile();

        try {
            SqlExecutor.execute(
                    dbConnection,
                    "SELECT 1",
                    (connection, statement) -> {
                        connection.setAutoCommit(false);

                        try {
                            for (String query : sql.split(";")) {
                                if (query.isBlank()) {
                                    continue;
                                }

                                try (var sqlStatement = connection.createStatement()) {
                                    sqlStatement.execute(query);
                                }
                            }

                            connection.commit();
                            return null;

                        } catch (SQLException exception) {
                            connection.rollback();
                            throw exception;
                        }
                    }
            );

            logger.info("Стандартные данные успешно инициализированы");

        } catch (SQLException exception) {
            logger.error("Не удалось инициализировать стандартные данные", exception);

            throw new IllegalStateException(
                    "Ошибка инициализации стандартных данных",
                    exception
            );
        }
    }

    /**
     * Загружает содержимое SQL-файла из ресурсов приложения.
     *
     * @return содержимое SQL-файла
     */
    private String loadSqlFile() {
        try (InputStream inputStream =
                     getClass().getResourceAsStream(DATA_FILE)) {

            if (inputStream == null) {
                throw new IllegalStateException(
                        "Не найден SQL-файл: " + DATA_FILE
                );
            }

            return new String(
                    inputStream.readAllBytes(),
                    StandardCharsets.UTF_8
            );

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Не удалось прочитать SQL-файл: " + DATA_FILE,
                    exception
            );
        }
    }
}