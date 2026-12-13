package org.example;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.*;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet; // Потокобезопасная коллекция

public class ChatServer {
    // Получаем экземпляр конфигурации
    private static final ConfigReader configReader = ConfigReader.getInstance();

    // Потокобезопасное множество для хранения всех подключенных клиентов.
    // CopyOnWriteArraySet позволяет безопасно изменять список из разных потоков.
    static Set<ClientHandler> clientHandlers = new CopyOnWriteArraySet<>();

    // Создаем логгер для этого класса (SLF4J)
    private static final Logger logger = LoggerFactory.getLogger(ChatServer.class);

    public static void main(String[] args) {
        // ServerSocket слушает указанный порт и ждет подключений
        try (ServerSocket serverSocket = new ServerSocket(configReader.getPort())) {
            logger.info("Waiting for clients...");
            while (true) {
                // accept() блокирует программу, пока не подключится новый клиент
                Socket socket = serverSocket.accept();
                logger.info("Client connected");
                // Создаем обработчик для нового клиента
                ClientHandler clientHandler = new ClientHandler(socket);
                clientHandlers.add(clientHandler); // Добавляем в общий список
                clientHandler.start(); // Запускаем поток для этого клиента
            }
        } catch (IOException ex) {
            logger.error("Server error {}", ex.getMessage());
        }
    }

    // Отправка сообщения ВСЕМ, кроме отправителя (широковещательная)
    static void broadcast(String message, ClientHandler excludeUser) {
        for (ClientHandler client : clientHandlers) {
            if (client != excludeUser) {
                client.sendMessage(message);
            }
        }
        logger.info("Broadcast: {}", message);
    }

    // Отправка сообщения КОНКРЕТНОМУ пользователю (личное)
    static void sendMessageToUser(String message, String username) {
        for (ClientHandler client : clientHandlers) {
            // Ищем пользователя по никнейму
            if (client.getUsername() != null && client.getUsername().equalsIgnoreCase(username)) {
                client.sendMessage(message);
                logger.info("Private message sent to: {}", username);
                return;
            }
        }
    }

    // Метод для вывода списка онлайн пользователей
    static String getOnlineUsers() {
        StringBuilder sb = new StringBuilder("Online users: ");
        for (ClientHandler client : clientHandlers) {
            sb.append(client.getUsername()).append(" ");
        }
        return sb.toString();
    }
}

// Отдельный поток для обслуживания одного клиента
class ClientHandler extends Thread {
    private final Socket socket;
    private PrintWriter writer; // Поток для отправки данных клиенту
    private String username; // Никнейм клиента
    private static final Logger logger = LoggerFactory.getLogger(ClientHandler.class);

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    // Метод, который выполняется в отдельном потоке
    public void run() {
        try (InputStream input = socket.getInputStream();
             BufferedReader reader = new BufferedReader(new InputStreamReader(input)); // Поток для чтения от клиента
             OutputStream output = socket.getOutputStream();
             PrintWriter writer = new PrintWriter(output, true)) { // Поток для записи клиенту

            this.writer = writer;
            // Запрашиваем имя при подключении
            writer.println("Enter your username:");
            this.username = reader.readLine();
            logger.info("Client connected with username {}", username);
            writer.println("Welcome to the chat, " + username + "!");

            String text;
            do {
                text = reader.readLine(); // Читаем сообщение от клиента
                if (text == null) break;

                if (text.equalsIgnoreCase("/list")) { // Команда списка
                    writer.println(ChatServer.getOnlineUsers());
                }
                else if (text.startsWith("@")) { // Личное сообщение (@User Привет)
                    int spaceIndex = text.indexOf(" ");
                    if (spaceIndex > 0) {
                        String recipient = text.substring(1, spaceIndex);
                        String msg = text.substring(spaceIndex + 1);
                        String formattedMsg = "[" + username + " -> " + recipient + "]: " + msg;
                        ChatServer.sendMessageToUser(formattedMsg, recipient);
                        writer.println(formattedMsg); // Отправляем копию себе
                    }
                }
                else { // Обычное сообщение — шлем всем
                    String formattedMsg = "[" + username + " -> ALL]: " + text;
                    logger.info("Broadcast message {} from {}", text, username);
                    ChatServer.broadcast(formattedMsg, this);
                }
            } while (!text.equalsIgnoreCase("exit")); // Выход из цикла

            socket.close(); // Закрываем сокет
        } catch (IOException ex) {
            System.out.println("Server exception: " + ex.getMessage());
        } finally {
            // Удаляем клиента из списка при отключении
            ChatServer.clientHandlers.remove(this);
            logger.info("Client {} disconnected", username);
        }
    }

    // Вспомогательный метод отправки
    void sendMessage(String message) {
        if (writer != null) {
            writer.println(message);
        }
    }

    String getUsername() {
        return username;
    }
}