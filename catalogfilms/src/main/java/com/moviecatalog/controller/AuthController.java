package com.moviecatalog.controller;

import com.moviecatalog.service.AuthService;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public void handleRequest(String method, String path, Map<String, String> headers,
                              InputStream input, OutputStream output) throws IOException {

        String origin = headers.get("Origin");

        // OPTIONS preflight
        if ("OPTIONS".equals(method)) {
            String response = "HTTP/1.1 200 OK\r\n" +
                    "Access-Control-Allow-Origin: " + (origin != null ? origin : "*") + "\r\n" +
                    "Access-Control-Allow-Methods: POST, OPTIONS\r\n" +
                    "Access-Control-Allow-Headers: Content-Type\r\n" +
                    "Access-Control-Allow-Credentials: true\r\n" +
                    "Access-Control-Max-Age: 3600\r\n" +
                    "Content-Length: 0\r\n\r\n";
            output.write(response.getBytes(StandardCharsets.UTF_8));
            return;
        }

        if ("/api/login".equals(path) && "POST".equals(method)) {
            handleLogin(headers, input, output, origin);
        } else if ("/api/logout".equals(path) && "POST".equals(method)) {
            handleLogout(output, origin);
        } else {
            sendError(output, 404, "Not found", origin);
        }
    }

    private void handleLogin(Map<String, String> headers, InputStream input,
                             OutputStream output, String origin) throws IOException {
        try {
            // Читаем тело запроса
            String body = readRequestBody(input);
            System.out.println("Login request body: " + body);

            // Парсим JSON
            Map<String, String> credentials = parseJson(body);
            String username = credentials.get("username");
            String password = credentials.get("password");

            System.out.println("Login attempt: " + username + "/" + password);

            String sessionId = "session-" + System.currentTimeMillis();

            String jsonResponse = "{\"success\":true,\"message\":\"Login successful\",\"sessionId\":\"" + sessionId + "\"}";
            byte[] jsonBytes = jsonResponse.getBytes(StandardCharsets.UTF_8);

            String responseHeaders = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: application/json; charset=utf-8\r\n" +
                    "Set-Cookie: sessionId=" + sessionId +
                    "; HttpOnly; Path=/; Max-Age=86400; Secure; SameSite=None\r\n" +  // ДОБАВЬТЕ Secure и SameSite=None
                    getCorsHeaders(origin) +
                    "Content-Length: " + jsonBytes.length + "\r\n\r\n";

            output.write(responseHeaders.getBytes(StandardCharsets.UTF_8));
            output.write(jsonBytes);

            System.out.println("Запрос успешно выполнен, session: " + sessionId);

        } catch (Exception e) {
            System.err.println("Произошла ошибка: " + e.getMessage());
            e.printStackTrace();
            sendError(output, 500, "Произошла ошибка: " + e.getMessage(), origin);
        }
    }

    private void handleLogout(OutputStream output, String origin) throws IOException {
        String jsonResponse = "{\"success\":true,\"message\":\"Logout successful\"}";
        byte[] jsonBytes = jsonResponse.getBytes(StandardCharsets.UTF_8);

        String response = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                "Set-Cookie: sessionId=; HttpOnly; Path=/; Max-Age=0\r\n" +
                getCorsHeaders(origin) +
                "Content-Length: " + jsonBytes.length + "\r\n\r\n";

        output.write(response.getBytes(StandardCharsets.UTF_8));
        output.write(jsonBytes);
    }

    private String readRequestBody(InputStream input) throws IOException {
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int length;
        while ((length = input.read(buffer)) != -1) {
            result.write(buffer, 0, length);
        }
        return result.toString(StandardCharsets.UTF_8);
    }

    private Map<String, String> parseJson(String json) {
        Map<String, String> map = new HashMap<>();
        try {
            // Удаляем лишние символы
            json = json.trim();
            if (json.startsWith("{") && json.endsWith("}")) {
                json = json.substring(1, json.length() - 1);
                String[] pairs = json.split(",");
                for (String pair : pairs) {
                    String[] keyValue = pair.split(":", 2);
                    if (keyValue.length == 2) {
                        String key = keyValue[0].trim().replace("\"", "");
                        String value = keyValue[1].trim().replace("\"", "");
                        map.put(key, value);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Произошла ошибка при парсинге JSON: " + json);
        }
        return map;
    }

    private void sendError(OutputStream output, int status, String message, String origin) throws IOException {
        String jsonResponse = "{\"error\":\"" + escapeJson(message) + "\"}";
        byte[] jsonBytes = jsonResponse.getBytes(StandardCharsets.UTF_8);

        String response = "HTTP/1.1 " + status + " " + getStatusText(status) + "\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                getCorsHeaders(origin) +
                "Content-Length: " + jsonBytes.length + "\r\n\r\n";

        output.write(response.getBytes(StandardCharsets.UTF_8));
        output.write(jsonBytes);
    }

    private String getCorsHeaders(String origin) {
        String allowedOrigin = (origin != null && !origin.isEmpty()) ? origin : "https://localhost:8443";
        return "Access-Control-Allow-Origin: " + allowedOrigin + "\r\n" +
                "Access-Control-Allow-Credentials: true\r\n" +
                "Access-Control-Expose-Headers: Set-Cookie\r\n" +  // ДОБАВЬТЕ ЭТО
                "Vary: Origin\r\n";
    }

    private String getStatusText(int status) {
        switch (status) {
            case 200: return "OK";
            case 400: return "Bad Request";
            case 401: return "Unauthorized";
            case 404: return "Not Found";
            case 500: return "Internal Server Error";
            default: return "Unknown";
        }
    }

    private String escapeJson(String input) {
        return input.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}