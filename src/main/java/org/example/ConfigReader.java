package org.example;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class ConfigReader {
    // Поля для хранения адреса и порта
    private final String host;
    private final int port;
    // Статическое поле для хранения единственного экземпляра класса (Паттерн Singleton)
    private static ConfigReader reader;

    // Приватный конструктор, чтобы нельзя было создать объект через new ConfigReader()
    private ConfigReader() {
        Properties properties = new Properties(); // Класс для работы с .properties файлами
        // Получаем файл application.properties из папки resources
        InputStream input = this.getClass()
                .getClassLoader()
                .getResourceAsStream("application.properties");
        try {
            properties.load(input); // Загружаем настройки из файла в память
            // Читаем значения по ключам и сохраняем в поля
            host = properties.getProperty("server.host");
            port = Integer.parseInt(properties.getProperty("server.port"));
        } catch (IOException e) {
            // Если файл не найден или произошла ошибка чтения — выбрасываем исключение
            throw new RuntimeException(e);
        }
    }

    // Геттеры для получения адреса и порта
    public String getHost() { return host; }
    public int getPort() { return port; }

    // Метод для получения единственного экземпляра класса (Синглтон)
    public static ConfigReader getInstance() {
        if (reader == null) { // Если объект еще не создан — создаем его
            reader = new ConfigReader();
        }
        return reader; // Возвращаем готовый объект
    }
}