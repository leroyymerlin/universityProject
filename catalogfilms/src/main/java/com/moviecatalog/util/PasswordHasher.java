package com.moviecatalog.util;

import org.mindrot.jbcrypt.BCrypt;

public class PasswordHasher {

    // Хешировать пароль
    public String hashPassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Пароль не может быть пустым");
        }
        return BCrypt.hashpw(password, BCrypt.gensalt(12));
    }

    // Проверить пароль
    public boolean verifyPassword(String password, String hashedPassword) {
        if (password == null || hashedPassword == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(password, hashedPassword);
        } catch (Exception e) {
            return false;
        }
    }
}
