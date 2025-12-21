package com.moviecatalog.util;

import com.moviecatalog.model.Session;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;

public class SessionManager {
    private final Map<String, Session> sessions;

    public SessionManager() {
        this.sessions = new ConcurrentHashMap<>();
        startSessionCleanupThread();
    }

    // Добавить сессию
    public void addSession(Session session) {
        sessions.put(session.getSessionId(), session);
    }

    // Удалить сессию
    public boolean removeSession(String sessionId) {
        Session session = sessions.remove(sessionId);
        return session != null;
    }

    // Получить сессию
    public Session getSession(String sessionId) {
        if (sessionId == null) {
            return null;
        }
        return sessions.get(sessionId);
    }

    // Проверить валидность сессии
    public boolean isValidSession(String sessionId) {
        Session session = getSession(sessionId);
        return session != null && session.isValidSession();
    }

    // Сгенерировать ID сессии
    public String generateSessionId() {
        return UUID.randomUUID() + "-" + System.currentTimeMillis();
    }

    // Удалить просроченные сессии
    public void cleanupExpiredSessions() {
        LocalDateTime now = LocalDateTime.now();
        sessions.entrySet().removeIf(entry -> {
            Session session = entry.getValue();
            return !session.isValidSession() || now.isAfter(session.getExpiresAt());
        });
    }

    // Запустить фоновый поток для очистки сессий
    private void startSessionCleanupThread() {
        Thread cleanupThread = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(30 * 60 * 1000); // Каждые 30 минут
                    cleanupExpiredSessions();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
        cleanupThread.setDaemon(true);
        cleanupThread.start();
    }
}