package com.moviecatalog.model;

import java.time.LocalDateTime;

public class Session {
    private String sessionId;
    private int adminId;
    private String username;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private boolean isValid;

    // Конструкторы
    public Session() {}

    public Session(String sessionId, int adminId, String username) {
        this.sessionId = sessionId;
        this.adminId = adminId;
        this.username = username;
        this.createdAt = LocalDateTime.now();
        this.expiresAt = LocalDateTime.now().plusHours(24); // 24 часа
        this.isValid = true;
    }

    // Геттеры и сеттеры
    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public int getAdminId() { return adminId; }
    public void setAdminId(int adminId) { this.adminId = adminId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }

    public boolean isValid() {
        return isValid && LocalDateTime.now().isBefore(expiresAt);
    }

    public void setValid(boolean valid) { this.isValid = valid; }

    // Проверка валидности сессии
    public boolean isValidSession() {
        return isValid && LocalDateTime.now().isBefore(expiresAt);
    }
}
