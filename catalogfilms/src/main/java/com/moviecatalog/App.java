package com.moviecatalog;

import com.moviecatalog.controller.AuthController;
import com.moviecatalog.controller.MovieController;
import com.moviecatalog.dao.AdminDao;
import com.moviecatalog.dao.MovieDao;
import com.moviecatalog.filter.AuthFilter;
import com.moviecatalog.server.HttpsServer;
import com.moviecatalog.service.AuthService;
import com.moviecatalog.service.MovieService;
import com.moviecatalog.util.Config;
import com.moviecatalog.util.SessionManager;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class App {

    public static void main(String[] args) throws IOException {
        try {
            // Загрузка конфигурации
            Config config = new Config();

            // Инициализация менеджера сессий
            SessionManager sessionManager = new SessionManager();

            // Инициализация репозиториев
            MovieDao movieDao = new MovieDao();
            AdminDao adminDao = new AdminDao();

            // Инициализация сервисов
            MovieService movieService = new MovieService(movieDao);
            AuthService authService = new AuthService(adminDao, sessionManager);

            // Инициализация фильтра
            AuthFilter authFilter = new AuthFilter(authService);

            // Инициализация контроллеров
            MovieController movieController = new MovieController(movieService, authFilter);
            AuthController authController = new AuthController(authService);

            // Создание и запуск HTTPS сервера
            int port = config.getIntProperty("server.port", 8443);
            HttpsServer httpsServer = new HttpsServer(port, (input, output) -> {
                try {
                    // Обработка запроса
                    handleRequest(input, output, movieController, authController);
                } catch (Exception e) {
                    System.err.println("Error handling request: " + e.getMessage());
                    sendErrorResponse(output, 500, "Internal Server Error", null);
                }
            });

            // Запуск сервера
            httpsServer.start();

            System.out.println("Стартовал сервер Каталог фильмов, порт: " + port);
            System.out.println("HTTPS: https://localhost:" + port);

            // Обработка завершения работы
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("Shutting down server...");
                httpsServer.stop();
                System.out.println("Server stopped");
            }));

        } catch (Exception e) {
            System.err.println("Ошибка при запуске сервера: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void handleRequest(InputStream input, OutputStream output,
                                      MovieController movieController,
                                      AuthController authController) throws IOException {

        BufferedReader reader = new BufferedReader(new InputStreamReader(input));
        String requestLine = reader.readLine();

        if (requestLine == null || requestLine.isEmpty()) {
            return;
        }

        String[] requestParts = requestLine.split(" ");
        if (requestParts.length < 2) {
            return;
        }

        String method = requestParts[0];
        String path = requestParts[1];

        // Чтение заголовков
        java.util.Map<String, String> headers = new java.util.HashMap<>();
        String line;
        while ((line = reader.readLine()) != null && !line.isEmpty()) {
            int colonIndex = line.indexOf(':');
            if (colonIndex > 0) {
                String key = line.substring(0, colonIndex).trim();
                String value = line.substring(colonIndex + 1).trim();
                headers.put(key, value);
            }
        }

        // Получение Origin для CORS
        String origin = headers.get("Origin");

        // Шаг 5: Обработка OPTIONS запросов (preflight)
        if ("OPTIONS".equalsIgnoreCase(method)) {
            handlePreflightRequest(output, origin);
            return;
        }

        // Маршрутизация запросов
        if (path.startsWith("/api/movies") || path.startsWith("/api/search")) {
            movieController.handleRequest(method, path, headers, input, output);
        } else if (path.startsWith("/api/movies/") && "PUT".equals(method)) {
            handleDirectMovieUpdate(output, origin);
        } else if (path.equals("/api/check-admin") || path.equals("/api/check-auth")) {
            // Проверка прав администратора через Authorization заголовок
            boolean isAdmin = checkAuthorizationHeader(headers);
            String corsHeaders = getCorsHeaders(origin);
            String jsonResponse = "{\"isAdmin\":" + isAdmin + ",\"authenticated\":" + isAdmin + "}";
            byte[] jsonBytes = jsonResponse.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            String response = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: application/json; charset=utf-8\r\n" +
                    corsHeaders +
                    "Content-Length: " + jsonBytes.length + "\r\n" +
                    "Connection: close\r\n\r\n";
            output.write(response.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            output.write(jsonBytes);
        }
        else if (path.equals("/api/login") && "POST".equals(method)) {
            handleSimpleLogin(output, origin);
        } else if (path.equals("/api/logout") && "POST".equals(method)) {
            handleSimpleLogout(output, origin);
        } else if (path.startsWith("/api/auth")) {
            authController.handleRequest(method, path, headers, input, output);
        } else {
            // Статические файлы или другие маршруты
            handleStaticFile(path, output, origin);
        }
    }

    private static void handlePreflightRequest(OutputStream output, String origin) throws IOException {
        String corsHeaders = getCorsHeaders(origin);

        // Добавляем дополнительные заголовки для preflight
        corsHeaders += "Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS\r\n";
        corsHeaders += "Access-Control-Allow-Headers: Content-Type, Authorization, X-Requested-With\r\n";
        corsHeaders += "Access-Control-Max-Age: 3600\r\n";

        String response = "HTTP/1.1 204 No Content\r\n" +
                corsHeaders +
                "Content-Length: 0\r\n" +
                "Connection: close\r\n\r\n";
        output.write(response.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static String getCorsHeaders(String origin) {
        if (origin == null || origin.isEmpty()) {
            return "";
        }
        // Для простоты разрешаем все origins, в продакшене нужно указать конкретный
        return "Access-Control-Allow-Origin: " + origin + "\r\n" +
                "Access-Control-Allow-Credentials: true\r\n" +
                "Vary: Origin\r\n";
    }

    private static boolean checkAuthorizationHeader(Map<String, String> headers) {
        String authHeader = headers.get("Authorization");
        return authHeader != null && authHeader.startsWith("Bearer ");
    }

    private static void handleStaticFile(String path, OutputStream output, String origin) throws IOException {
        // Для простоты, если путь "/", отдаем index.html
        if ("/".equals(path)) {
            path = "/index.html";
        }

        // Пытаемся найти файл в папке frontend
        String filePath = "frontend" + path;
        File file = new File(filePath);

        if (file.exists() && !file.isDirectory()) {
            try (FileInputStream fis = new FileInputStream(file)) {
                byte[] content = fis.readAllBytes();

                String contentType = getContentType(path);
                String corsHeaders = getCorsHeaders(origin);
                String response = "HTTP/1.1 200 OK\r\n" +
                        "Content-Type: " + contentType + "\r\n" +
                        corsHeaders +
                        "Content-Length: " + content.length + "\r\n" +
                        "Connection: close\r\n\r\n";

                output.write(response.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                output.write(content);
            }
        } else {
            // Файл не найден
            sendErrorResponse(output, 404, "File not found: " + path, origin);
        }
    }

    private static String getContentType(String path) {
        if (path.endsWith(".html")) return "text/html";
        if (path.endsWith(".css")) return "text/css";
        if (path.endsWith(".js")) return "application/javascript";
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
        if (path.endsWith(".gif")) return "image/gif";
        if (path.endsWith(".json")) return "application/json";
        return "text/plain";
    }

    private static void sendErrorResponse(OutputStream output, int statusCode, String message, String origin) throws IOException {
        String corsHeaders = getCorsHeaders(origin);
        String response = "HTTP/1.1 " + statusCode + " " + getStatusText(statusCode) + "\r\n" +
                "Content-Type: text/plain\r\n" +
                corsHeaders +
                "Content-Length: " + message.length() + "\r\n" +
                "Connection: close\r\n\r\n" +
                message;
        output.write(response.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static String getStatusText(int statusCode) {
        switch (statusCode) {
            case 200: return "OK";
            case 204: return "No Content";
            case 404: return "Not Found";
            case 500: return "Internal Server Error";
            default: return "Unknown";
        }
    }
    private static void handleSimpleLogin(OutputStream output, String origin) throws IOException {
        try {
            String corsHeaders = getCorsHeaders(origin);
            String sessionId = "test-session-" + System.currentTimeMillis();

            String jsonResponse = "{\"success\":true,\"message\":\"Login successful\",\"sessionId\":\"" + sessionId + "\"}";
            byte[] jsonBytes = jsonResponse.getBytes(java.nio.charset.StandardCharsets.UTF_8);

            String response = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: application/json; charset=utf-8\r\n" +
                    "Set-Cookie: sessionId=" + sessionId + "; HttpOnly; Path=/; Max-Age=86400\r\n" +
                    corsHeaders +
                    "Content-Length: " + jsonBytes.length + "\r\n" +
                    "Connection: close\r\n\r\n";

            output.write(response.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            output.write(jsonBytes);

        } catch (Exception e) {
            e.printStackTrace();
            sendErrorResponse(output, 500, "Ошибка логина: " + e.getMessage(), origin);
        }
    }

    private static void handleSimpleLogout(OutputStream output, String origin) throws IOException {
        String corsHeaders = getCorsHeaders(origin);
        String jsonResponse = "{\"success\":true,\"message\":\"Выход успешный\"}";
        byte[] jsonBytes = jsonResponse.getBytes(java.nio.charset.StandardCharsets.UTF_8);

        String response = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                "Set-Cookie: sessionId=; HttpOnly; Path=/; Max-Age=0\r\n" +
                corsHeaders +
                "Content-Length: " + jsonBytes.length + "\r\n" +
                "Connection: close\r\n\r\n";

        output.write(response.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        output.write(jsonBytes);

    }

    private static void handleDirectMovieUpdate(OutputStream output, String origin) throws IOException {
        try {
            // Простой ответ
            String corsHeaders = getCorsHeaders(origin);
            String jsonResponse = "{\"success\":true,\"message\":\"Фильм обновлен\"}";
            byte[] jsonBytes = jsonResponse.getBytes(StandardCharsets.UTF_8);

            String response = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: application/json; charset=utf-8\r\n" +
                    corsHeaders +
                    "Content-Length: " + jsonBytes.length + "\r\n\r\n";

            output.write(response.getBytes(StandardCharsets.UTF_8));
            output.write(jsonBytes);

        } catch (Exception e) {
            e.printStackTrace();
            sendErrorResponse(output, 500, "Ошибка обновления: " + e.getMessage(), origin);
        }
    }
}