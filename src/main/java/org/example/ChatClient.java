package org.example;

import java.io.*;
import java.net.*;

public class ChatClient {
    private static final ConfigReader reader = ConfigReader.getInstance();

    public static void main(String[] args) {
        // Подключаемся к серверу по данным из конфига
        try (Socket socket = new Socket(reader.getHost(), reader.getPort());
             BufferedReader consoleReader = new BufferedReader(new InputStreamReader(System.in)); // Чтение с клавиатуры
             PrintWriter writer = new PrintWriter(socket.getOutputStream(), true); // Отправка серверу
             BufferedReader serverReader = new BufferedReader(new InputStreamReader(socket.getInputStream()))) { // Чтение от сервера
            System.out.println("Connected to the chat server");

            // Читаем запрос имени от сервера
            System.out.print(serverReader.readLine() + " ");
            String username = consoleReader.readLine();
            writer.println(username); // Отправляем имя на сервер

            // ЗАПУСКАЕМ ПОТОК ДЛЯ ПРОСЛУШИВАНИЯ СЕРВЕРА
            // Если этого не сделать, клиент не сможет принимать сообщения, пока ждет ввода с клавиатуры
            new Thread(() -> {
                try {
                    String serverResponse;
                    while ((serverResponse = serverReader.readLine()) != null) {
                        System.out.println(serverResponse);
                    }
                } catch (IOException e) {
                    System.out.println("Disconnected from server.");
                }
            }).start();

            // ГЛАВНЫЙ ПОТОК ЧИТАЕТ ВВОД С КЛАВИАТУРЫ И ОТПРАВЛЯЕТ НА СЕРВЕР
            String userInput;
            while ((userInput = consoleReader.readLine()) != null) {
                writer.println(userInput);
                if (userInput.equalsIgnoreCase("exit")) {
                    break; // Выход
                }
            }

        } catch (UnknownHostException ex) {
            System.out.println("Server not found: " + ex.getMessage());
        } catch (IOException ex) {
            System.out.println("I/O error: " + ex.getMessage());
        }
    }
}