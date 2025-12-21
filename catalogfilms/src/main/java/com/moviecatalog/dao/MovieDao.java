package com.moviecatalog.dao;

import com.moviecatalog.model.Movie;
import com.moviecatalog.repository.DatabaseManager;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MovieDao {
    private final DatabaseManager dbManager;

    public MovieDao() {
        this.dbManager = DatabaseManager.getInstance();
    }

    // Создать фильм
    public boolean create(Movie movie) {
        String sql = "INSERT INTO movies (title, year, director, poster_url) VALUES (?, ?, ?, ?)";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, movie.getTitle());
            pstmt.setInt(2, movie.getYear());
            pstmt.setString(3, movie.getDirector());
            pstmt.setString(4, movie.getPosterUrl());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        movie.setId(generatedKeys.getInt(1));
                    }
                }
                dbManager.commit();
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Error creating movie: " + e.getMessage());
        }
        return false;
    }

    // Получить фильм по ID
    public Movie findById(int id) {
        String sql = "SELECT * FROM movies WHERE id = ?";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToMovie(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error finding movie by id: " + e.getMessage());
        }
        return null;
    }

    // Получить все фильмы
    public List<Movie> findAll() {
        List<Movie> movies = new ArrayList<>();
        String sql = "SELECT * FROM movies ORDER BY title";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                movies.add(mapResultSetToMovie(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error finding all movies: " + e.getMessage());
        }
        return movies;
    }

    // Поиск фильмов
    public List<Movie> search(String query) {
        List<Movie> movies = new ArrayList<>();
        String sql = "SELECT * FROM movies WHERE title ILIKE ? OR director ILIKE ? OR CAST(year AS TEXT) ILIKE ? ORDER BY title";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            String searchPattern = "%" + query + "%";
            pstmt.setString(1, searchPattern);
            pstmt.setString(2, searchPattern);
            pstmt.setString(3, searchPattern);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    movies.add(mapResultSetToMovie(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error searching movies: " + e.getMessage());
        }
        return movies;
    }

    // Обновить фильм
    public boolean update(Movie movie) {
        String sql = "UPDATE movies SET title = ?, year = ?, director = ?, poster_url = ? WHERE id = ?";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, movie.getTitle());
            pstmt.setInt(2, movie.getYear());
            pstmt.setString(3, movie.getDirector());
            pstmt.setString(4, movie.getPosterUrl());
            pstmt.setInt(5, movie.getId());

            int affectedRows = pstmt.executeUpdate();
            dbManager.commit();
            return affectedRows > 0;
        } catch (SQLException e) {
            System.err.println("Error updating movie: " + e.getMessage());
        }
        return false;
    }

    // Удалить фильм
    public boolean delete(int id) {
        String sql = "DELETE FROM movies WHERE id = ?";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            int affectedRows = pstmt.executeUpdate();
            dbManager.commit();
            return affectedRows > 0;
        } catch (SQLException e) {
            System.err.println("Error deleting movie: " + e.getMessage());
        }
        return false;
    }

    // Маппинг ResultSet в объект Movie
    private Movie mapResultSetToMovie(ResultSet rs) throws SQLException {
        Movie movie = new Movie();
        movie.setId(rs.getInt("id"));
        movie.setTitle(rs.getString("title"));
        movie.setYear(rs.getInt("year"));
        movie.setDirector(rs.getString("director"));
        movie.setPosterUrl(rs.getString("poster_url"));

        return movie;
    }
}
