package ru.urfu.converterbot.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class PropertiesReader {
    public Properties read(String fileName) throws IOException {
        var properties = new Properties();
        try (InputStream input = new FileInputStream(fileName)) {
            properties.load(input);
        } catch (IOException e) {
            throw new IOException("Не удалось прочитать конфигурацию: " + fileName, e);
        }
        return properties;
    }
}
