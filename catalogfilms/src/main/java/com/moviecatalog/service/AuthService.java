package com.moviecatalog.service;

import com.moviecatalog.dao.AdminDao;
import com.moviecatalog.model.Admin;
import com.moviecatalog.model.Session;
import com.moviecatalog.util.PasswordHasher;
import com.moviecatalog.util.SessionManager;

import java.util.Map;

public class AuthService {
    private final AdminDao adminDao;
    private final SessionManager sessionManager;
    private final PasswordHasher passwordHasher;

    public AuthService(AdminDao adminDao, SessionManager sessionManager) {
        this.adminDao = adminDao;
        this.sessionManager = sessionManager;
        this.passwordHasher = new PasswordHasher();
    }

    // Аутентификация администратора
    public Session authenticate(String username, String password) {
        // Найти администратора по имени пользователя
        Admin admin = adminDao.findByUsername(username);

        if (admin == null) {
            return null; // Пользователь не найден
        }

        // Проверить пароль
        if (!passwordHasher.verifyPassword(password, admin.getPasswordHash())) {
            return null; // Неверный пароль
        }

        // Создать сессию
        String sessionId = sessionManager.generateSessionId();
        Session session = new Session(sessionId, admin.getId(), admin.getUsername());

        // Сохранить сессию
        sessionManager.addSession(session);

        return session;
    }

    // Выход из системы
    public boolean logout(String sessionId) {
        return sessionManager.removeSession(sessionId);
    }

    // Проверить валидность сессии
    public boolean isValidSession(String sessionId) {
        return sessionManager.isValidSession(sessionId);
    }

    // Получить сессию по ID
    public Session getSession(String sessionId) {
        return sessionManager.getSession(sessionId);
    }

    // Проверить, является ли пользователь администратором
    public boolean isAdmin(String sessionId) {
        Session session = sessionManager.getSession(sessionId);
        return session != null && session.isValidSession();
    }

    public void refreshSession(String sessionId) {
        Session session = sessionManager.getSession(sessionId);
        if (session != null && session.isValidSession()) {
            // Обновляем время истечения сессии (и например, добавляем еще 1 час)
            session.setExpiresAt(java.time.LocalDateTime.now().plusHours(1));
        }
    }

    // Извлечение сессии из cookies
    public Session getSessionFromCookies(Map<String, String> cookies) {
        String sessionId = cookies.get("sessionId");
        if (sessionId != null && !sessionId.isEmpty()) {
            return getSession(sessionId);
        }
        return null;
    }
}
