package com.moviecatalog.controller;

import com.moviecatalog.filter.AuthFilter;
import com.moviecatalog.model.Movie;
import com.moviecatalog.service.MovieService;
import com.moviecatalog.util.JsonParser;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MovieController {

    private static final String ERR_ENDPOINT = "Ошибка эндпоинта";
    private static final String ERR_COMMON = "Произошла ошибка";
    private static final String LOG_SUCCESS = "";
    private static final String ERR_NOT_VALID_ID = "Невалидный ID фильма";
    private static final String ERR_NOT_FOUND = "Не удалось найти фильм";
    private static final String ERR_NOT_DATA_VALID = "Невалидные данные фильма";
    private static final String ERR_NOT_CREATE = "Не удалось создать фильм";
    private static final String ERR_NOT_UPDATE = "Не удалось обновить фильм";
    private static final String ERR_NOT_DELETE = "Не удалось удалить фильм";

    private final MovieService movieService;
    private final AuthFilter authFilter;
    private final JsonParser jsonParser;

    public MovieController(MovieService movieService, AuthFilter authFilter) {
        this.movieService = movieService;
        this.authFilter = authFilter;
        this.jsonParser = new JsonParser();
    }

    // Обработка запросов
    public void handleRequest(String method, String path, Map<String, String> headers,
                              InputStream inputStream, OutputStream outputStream) throws IOException {

        // Обработка preflight OPTIONS запросов
        if ("OPTIONS".equals(method)) {
            handleOptionsRequest(outputStream);
            return;
        }

        // Обработка CORS для всех запросов
        addCorsHeaders(outputStream);

        try {
            switch (method) {
                case "GET":
                    handleGetRequest(path, headers, outputStream);
                    break;
                case "POST":
                    handlePostRequest(path, headers, inputStream, outputStream);
                    break;
                case "PUT":
                    handlePutRequest(path, headers, inputStream, outputStream);
                    break;
                case "DELETE":
                    handleDeleteRequest(path, headers, outputStream);
                    break;
                default:
                    sendMethodNotAllowed(outputStream);
            }
        } catch (Exception e) {
            sendInternalServerError(outputStream, ERR_COMMON + e.getMessage());
        }
    }

    // Обработка OPTIONS запросов (CORS preflight)
    private void handleOptionsRequest(OutputStream outputStream) throws IOException {
        String response = "HTTP/1.1 200 OK\r\n" +
                "Access-Control-Allow-Origin: https://localhost:8443\r\n" +
                "Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS\r\n" +
                "Access-Control-Allow-Headers: Content-Type, Cookie, Authorization\r\n" +
                "Access-Control-Allow-Credentials: true\r\n" +
                "Access-Control-Max-Age: 86400\r\n" +
                "Content-Length: 0\r\n" +
                "\r\n";
        outputStream.write(response.getBytes(StandardCharsets.UTF_8));
    }

    // Добавление CORS заголовков
    private void addCorsHeaders(OutputStream outputStream) throws IOException {
    }

    // Обработка GET запросов
    private void handleGetRequest(String path, Map<String, String> headers,
                                  OutputStream outputStream) throws IOException {

        // Извлекаем путь без query параметров
        String pathWithoutQuery = path.contains("?") ? path.substring(0, path.indexOf("?")) : path;

        // Извлекаем query параметры
        Map<String, String> queryParams = extractQueryParams(path);

        if ("/api/movies".equals(pathWithoutQuery)) {
            // Получить все фильмы
            List<Movie> movies = movieService.getAllMovies();
            sendJsonResponse(outputStream, jsonParser.toJson(movies));

        } else if (pathWithoutQuery.startsWith("/api/movies/")) {
            // Получить конкретный фильм
            try {
                int id = extractIdFromPath(pathWithoutQuery);
                Movie movie = movieService.getMovieById(id);

                if (movie != null) {
                    sendJsonResponse(outputStream, jsonParser.toJson(movie));
                } else {
                    sendNotFound(outputStream, ERR_NOT_FOUND);
                }
            } catch (NumberFormatException e) {
                sendBadRequest(outputStream, ERR_NOT_VALID_ID);
            }

        } else if ("/api/search".equals(pathWithoutQuery)) {
            // Поиск фильмов через query параметры
            String query = queryParams.get("query");
            List<Movie> movies = movieService.searchMovies(query);
            sendJsonResponse(outputStream, jsonParser.toJson(movies));

        } else {
            sendNotFound(outputStream, ERR_ENDPOINT);
        }
    }

    // Обработка POST запросов (создание фильма)
    private void handlePostRequest(String path, Map<String, String> headers, InputStream inputStream,
                                   OutputStream outputStream) throws IOException {

        String pathWithoutQuery = path.contains("?") ? path.substring(0, path.indexOf("?")) : path;

        switch (pathWithoutQuery) {
            case "/api/login":
                handleLogin(inputStream, outputStream);
                return;
            case "/api/logout":
                handleLogout(outputStream);
                return;
            case "/api/movies":
                // Прочитать тело запроса
                String body = readRequestBody(inputStream);

                try {
                    // Парсить JSON
                    Movie movie = jsonParser.fromJson(body, Movie.class);

                    if (movie == null || movie.getTitle() == null || movie.getTitle().isEmpty()) {
                        sendBadRequest(outputStream, ERR_NOT_DATA_VALID);
                        return;
                    }

                    // Создать фильм
                    boolean success = movieService.createMovie(movie);

                    if (success) {
                        sendJsonResponse(outputStream, jsonParser.toJson(movie), 201);
                    } else {
                        sendInternalServerError(outputStream, ERR_NOT_CREATE);
                    }
                } catch (IllegalArgumentException e) {
                    sendBadRequest(outputStream, e.getMessage());
                }
                break;
            default:
                sendNotFound(outputStream, ERR_ENDPOINT);
                break;
        }

    }

    // Обработка PUT запросов (обновление фильма)
    private void handlePutRequest(String path, Map<String, String> headers, InputStream inputStream,
                                  OutputStream outputStream) throws IOException {

        String pathWithoutQuery = path.contains("?") ? path.substring(0, path.indexOf("?")) : path;

        if (pathWithoutQuery.startsWith("/api/movies/")) {
            try {

                int id = extractIdFromPath(pathWithoutQuery);

                // Прочитать тело запроса
                String body = readRequestBody(inputStream);

                // Парсить JSON
                Movie movie = jsonParser.fromJson(body, Movie.class);

                if (movie == null) {
                    sendBadRequest(outputStream, ERR_NOT_DATA_VALID);
                    return;
                }

                // Установить ID
                movie.setId(id);

                // Обновить фильм
                boolean success = movieService.updateMovie(movie);

                if (success) {
                    // Получить обновленный фильм
                    Movie updatedMovie = movieService.getMovieById(id);
                    if (updatedMovie != null) {
                        sendJsonResponse(outputStream, jsonParser.toJson(updatedMovie));
                    } else {
                        sendJsonResponse(outputStream, "{\"success\":true,\"message\":\"Фильм не найден или ошибка обновления фильма\"}");
                    }
                } else {
                    sendNotFound(outputStream, ERR_NOT_UPDATE);
                }
            } catch (NumberFormatException e) {
                sendBadRequest(outputStream, ERR_NOT_VALID_ID);
            } catch (IllegalArgumentException e) {
                sendBadRequest(outputStream, e.getMessage());
            } catch (Exception e) {
                e.printStackTrace();
                sendInternalServerError(outputStream, ERR_NOT_UPDATE + e.getMessage());
            }
        } else {
            sendNotFound(outputStream, ERR_ENDPOINT);
        }
    }

    // Обработка DELETE запросов
    private void handleDeleteRequest(String path, Map<String, String> headers,
                                     OutputStream outputStream) throws IOException {

        String pathWithoutQuery = path.contains("?") ? path.substring(0, path.indexOf("?")) : path;

        if (pathWithoutQuery.startsWith("/api/movies/")) {

            try {
                int id = extractIdFromPath(pathWithoutQuery);

                // Удалить фильм
                boolean success = movieService.deleteMovie(id);

                if (success) {
                    sendJsonResponse(outputStream, "{\"success\":true,\"message\":\"Фильм успешно удален\"}");
                } else {
                    sendNotFound(outputStream, ERR_NOT_FOUND);
                }
            } catch (NumberFormatException e) {
                sendBadRequest(outputStream, ERR_NOT_VALID_ID);
            }
        } else {
            sendNotFound(outputStream, ERR_ENDPOINT);
        }
    }

    // Проверить авторизацию через Authorization заголовок
    private boolean checkAuthorization(Map<String, String> headers) {
        if (headers == null) {
            return false;
        }

        String authHeader = headers.get("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            return true;
        }

        String cookieHeader = headers.get("Cookie");
        return cookieHeader != null && cookieHeader.contains("sessionId=");
    }


    // Извлечь ID
    private int extractIdFromPath(String path) throws NumberFormatException {
        String[] parts = path.split("/");
        String idStr = parts[parts.length - 1];
        // Удаляем возможные query параметры
        if (idStr.contains("?")) {
            idStr = idStr.substring(0, idStr.indexOf("?"));
        }
        return Integer.parseInt(idStr);
    }

    // Извлечь query параметры из пути
    private Map<String, String> extractQueryParams(String path) {
        Map<String, String> params = new HashMap<>();

        if (path.contains("?")) {
            String queryString = path.substring(path.indexOf("?") + 1);
            String[] pairs = queryString.split("&");

            for (String pair : pairs) {
                String[] keyValue = pair.split("=", 2);
                if (keyValue.length == 2) {
                    String key = java.net.URLDecoder.decode(keyValue[0], StandardCharsets.UTF_8);
                    String value = java.net.URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8);
                    params.put(key, value);
                } else if (keyValue.length == 1) {
                    // Параметр без значения
                    params.put(keyValue[0], "");
                }
            }
        }
        return params;
    }

    // Прочитать тело запроса
    private String readRequestBody(InputStream inputStream) {
        try {
            // Простое чтение - читаем все, что есть
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] data = new byte[4096];
            int bytesRead;

            // Читаем с ограничением по времени
            long startTime = System.currentTimeMillis();
            int totalBytes = 0;

            while (true) {
                // Проверяем, есть ли данные для чтения без блокировки
                if (inputStream.available() > 0) {
                    bytesRead = inputStream.read(data);
                    if (bytesRead == -1) {
                        break;
                    }
                    buffer.write(data, 0, bytesRead);
                    totalBytes += bytesRead;

                    // Если мы прочитали достаточно, выходим
                    if (totalBytes > 1024 * 10) {
                        break;
                    }
                } else {
                    // Нет данных, проверяем таймаут
                    if (System.currentTimeMillis() - startTime > 1000) { // 1 секунда таймаут
                        break;
                    }
                }
            }

            return buffer.toString(StandardCharsets.UTF_8);

        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    // Обработка входа (для примера, в реальности лучше в AuthController)
    private void handleLogin(InputStream inputStream, OutputStream outputStream) throws IOException {
        // Здесь должна быть логика входа через AuthService
        String body = readRequestBody(inputStream);

        String sessionId = "session-" + System.currentTimeMillis();
        String responseJson = "{\"success\":true,\"message\":\"Успешный вход\",\"sessionId\":\"" + sessionId + "\"}";
        byte[] jsonBytes = responseJson.getBytes(StandardCharsets.UTF_8);

        String response = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                // Также устанавливаем cookie для обратной совместимости
                "Set-Cookie: sessionId=" + sessionId + "; HttpOnly; Path=/; Max-Age=86400; Secure; SameSite=None\r\n" +
                buildCorsHeaders() +
                "Content-Length: " + jsonBytes.length + "\r\n" +
                "\r\n";
        outputStream.write(response.getBytes(StandardCharsets.UTF_8));
        outputStream.write(jsonBytes);
    }

    // Обработка выхода
    private void handleLogout(OutputStream outputStream) throws IOException {
        String responseJson = "{\"success\":true,\"message\":\"Успешный вход\"}";
        byte[] jsonBytes = responseJson.getBytes(StandardCharsets.UTF_8);
        String response = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                // Удаляем cookie
                "Set-Cookie: sessionId=; HttpOnly; Path=/; Max-Age=0\r\n" +
                buildCorsHeaders() +
                "Content-Length: " + jsonBytes.length + "\r\n" +
                "\r\n";
        outputStream.write(response.getBytes(StandardCharsets.UTF_8));
        outputStream.write(jsonBytes);
    }

    // Вспомогательные методы для отправки ответов с CORS

    private void sendJsonResponse(OutputStream outputStream, String json) throws IOException {
        sendJsonResponse(outputStream, json, 200);
    }

    private void sendJsonResponse(OutputStream outputStream, String json, int statusCode) throws IOException {
        String statusText = getStatusText(statusCode);
        byte[] jsonBytes = json.getBytes(StandardCharsets.UTF_8);
        String response = "HTTP/1.1 " + statusCode + " " + statusText + "\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                buildCorsHeaders() +
                "Content-Length: " + jsonBytes.length + "\r\n" +
                "\r\n";
        outputStream.write(response.getBytes(StandardCharsets.UTF_8));
        outputStream.write(jsonBytes);
    }

    private void sendUnauthorized(OutputStream outputStream) throws IOException {
        String json = "{\"error\":\"Unauthorized\"}";
        byte[] jsonBytes = json.getBytes(StandardCharsets.UTF_8);
        String response = "HTTP/1.1 401 Unauthorized\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                buildCorsHeaders() +
                "Content-Length: " + jsonBytes.length + "\r\n" +
                "\r\n";
        outputStream.write(response.getBytes(StandardCharsets.UTF_8));
        outputStream.write(jsonBytes);
    }

    private void sendNotFound(OutputStream outputStream, String message) throws IOException {
        String json = "{\"error\":\"" + escapeJsonString(message) + "\"}";
        byte[] jsonBytes = json.getBytes(StandardCharsets.UTF_8);
        String response = "HTTP/1.1 404 Not Found\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                buildCorsHeaders() +
                "Content-Length: " + jsonBytes.length + "\r\n" +
                "\r\n";
        outputStream.write(response.getBytes(StandardCharsets.UTF_8));
        outputStream.write(jsonBytes);
    }

    private void sendBadRequest(OutputStream outputStream, String message) throws IOException {
        String json = "{\"error\":\"" + escapeJsonString(message) + "\"}";
        byte[] jsonBytes = json.getBytes(StandardCharsets.UTF_8);
        String response = "HTTP/1.1 400 Bad Request\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                buildCorsHeaders() +
                "Content-Length: " + jsonBytes.length + "\r\n" +
                "\r\n";
        outputStream.write(response.getBytes(StandardCharsets.UTF_8));
        outputStream.write(jsonBytes);
    }

    private void sendMethodNotAllowed(OutputStream outputStream) throws IOException {
        String response = "HTTP/1.1 405 Method Not Allowed\r\n" +
                "Content-Type: text/plain; charset=utf-8\r\n" +
                buildCorsHeaders() +
                "Content-Length: 18\r\n" +
                "\r\n" +
                "Method Not Allowed";
        outputStream.write(response.getBytes(StandardCharsets.UTF_8));
    }

    private void sendInternalServerError(OutputStream outputStream, String message) throws IOException {
        String json = "{\"error\":\"" + escapeJsonString(message) + "\"}";
        byte[] jsonBytes = json.getBytes(StandardCharsets.UTF_8);
        String response = "HTTP/1.1 500 Internal Server Error\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                buildCorsHeaders() +
                "Content-Length: " + jsonBytes.length + "\r\n" +
                "\r\n";
        outputStream.write(response.getBytes(StandardCharsets.UTF_8));
        outputStream.write(jsonBytes);
    }

    // Создание CORS заголовков
    private String buildCorsHeaders() {
        return "Access-Control-Allow-Origin: https://localhost:8443\r\n" +
                "Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS\r\n" +
                "Access-Control-Allow-Headers: Content-Type, Cookie, Authorization\r\n" +
                "Access-Control-Allow-Credentials: true\r\n" +
                "Access-Control-Max-Age: 86400\r\n";
    }

    private String getStatusText(int statusCode) {
        switch (statusCode) {
            case 200: return "OK";
            case 201: return "Created";
            case 400: return "Bad Request";
            case 401: return "Unauthorized";
            case 403: return "Forbidden";
            case 404: return "Not Found";
            case 405: return "Method Not Allowed";
            case 500: return "Internal Server Error";
            default: return "Unknown";
        }
    }

    // Экранирование строк для JSON
    private String escapeJsonString(String input) {
        if (input == null) {
            return "";
        }
        return input.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}