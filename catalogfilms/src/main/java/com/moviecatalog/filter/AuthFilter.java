package com.moviecatalog.filter;

import com.moviecatalog.model.Session;
import com.moviecatalog.service.AuthService;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class AuthFilter {
    private final AuthService authService;

    public AuthFilter(AuthService authService) {
        this.authService = authService;
    }

    // Проверить авторизацию для запроса
    public boolean checkAuthorization(Map<String, String> headers, OutputStream outputStream) throws IOException {
        // Извлечь cookies из заголовков
        Map<String, String> cookies = extractCookies(headers);

        // Получить сессию из cookies
        Session session = authService.getSessionFromCookies(cookies);

        // Проверить валидность сессии
        if (session == null || !session.isValidSession()) {
            sendUnauthorizedResponse(outputStream);
            return false;
        }

        authService.refreshSession(session.getSessionId());

        return true;
    }

    // Проверить, является ли пользователь администратором
    public boolean isAdmin(Map<String, String> headers) {
        System.out.println("=== DEBUG AuthFilter.isAdmin() ===");
        System.out.println("Headers: " + headers);

        // Извлекаем cookies
        String cookieHeader = headers.get("Cookie");
        System.out.println("Cookie header: " + cookieHeader);

        if (cookieHeader != null) {
            // Парсим cookies
            String[] cookies = cookieHeader.split(";");
            for (String cookie : cookies) {
                cookie = cookie.trim();
                if (cookie.startsWith("sessionId=")) {
                    String sessionId = cookie.substring("sessionId=".length());
                    System.out.println("Found sessionId: " + sessionId);

                    // Проверяем сессию
                    boolean isValid = authService.isValidSession(sessionId);
                    System.out.println("Session valid: " + isValid);
                    return isValid;
                }
            }
        }

        System.out.println("No valid session found");
        return false;
    }

    // Извлечь cookies из заголовков
    private Map<String, String> extractCookies(Map<String, String> headers) {
        Map<String, String> cookies = new HashMap<>();

        String cookieHeader = headers.get("Cookie");
        if (cookieHeader != null && !cookieHeader.isEmpty()) {
            String[] cookiePairs = cookieHeader.split(";\\s*");
            for (String cookiePair : cookiePairs) {
                int equalsIndex = cookiePair.indexOf('=');
                if (equalsIndex > 0) {
                    String name = cookiePair.substring(0, equalsIndex);
                    String value = cookiePair.substring(equalsIndex + 1);
                    cookies.put(name, value);
                }
            }
        }

        return cookies;
    }

    // Отправить ответ "Unauthorized"
    private void sendUnauthorizedResponse(OutputStream outputStream) throws IOException {
        String response = "HTTP/1.1 401 Unauthorized\r\n" +
                "Content-Type: application/json\r\n" +
                "Content-Length: 37\r\n" +
                "Connection: close\r\n\r\n" +
                "{\"error\":\"Authentication required\"}";
        outputStream.write(response.getBytes(StandardCharsets.UTF_8));
    }

}