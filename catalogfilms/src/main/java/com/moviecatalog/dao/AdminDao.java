package com.moviecatalog.dao;

import com.moviecatalog.model.Admin;
import com.moviecatalog.repository.DatabaseManager;

import java.sql.*;
import java.time.LocalDateTime;

public class AdminDao {
    private final DatabaseManager dbManager;

    public AdminDao() {
        this.dbManager = DatabaseManager.getInstance();
    }

    // Найти администратора по имени пользователя
    public Admin findByUsername(String username) {
        String sql = "SELECT * FROM admins WHERE username = ?";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToAdmin(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("Не удалось найти администратора " + e.getMessage());
        }
        return null;
    }

    // Создать администратора
    public boolean create(Admin admin) {
        String sql = "INSERT INTO admins (username, password_hash, email) VALUES (?, ?, ?)";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, admin.getUsername());
            pstmt.setString(2, admin.getPasswordHash());
            pstmt.setString(3, admin.getEmail());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        admin.setId(generatedKeys.getInt(1));
                    }
                }
                dbManager.commit();
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Не удалось найти администратора " + e.getMessage());
        }
        return false;
    }

    // Маппинг ResultSet в объект Admin
    private Admin mapResultSetToAdmin(ResultSet rs) throws SQLException {
        Admin admin = new Admin();
        admin.setId(rs.getInt("id"));
        admin.setUsername(rs.getString("username"));
        admin.setPasswordHash(rs.getString("password_hash"));
        admin.setEmail(rs.getString("email"));


        if (rs.getTimestamp("last_login") != null) {
            admin.setLastLogin(rs.getTimestamp("last_login").toLocalDateTime());
        }

        return admin;
    }
}
