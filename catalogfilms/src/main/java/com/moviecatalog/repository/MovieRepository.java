package com.moviecatalog.repository;

import com.moviecatalog.model.Movie;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MovieRepository {
    private final Connection connection;

    public MovieRepository(Connection connection) {
        this.connection = connection;
    }

    // Получить все фильмы (безопасный запрос)
    public List<Movie> findAll() throws SQLException {
        List<Movie> movies = new ArrayList<>();
        String sql = "SELECT * FROM movies ORDER BY id";

        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                movies.add(mapResultSetToMovie(rs));
            }
        }
        return movies;
    }

    // Поиск фильмов (защищенный от SQL-инъекций)
    public List<Movie> search(String query) throws SQLException {
        List<Movie> movies = new ArrayList<>();
        String sql = "SELECT * FROM movies WHERE title ILIKE ? OR director ILIKE ? OR CAST(year AS TEXT) ILIKE ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            String searchPattern = "%" + query + "%";
            pstmt.setString(1, searchPattern);
            pstmt.setString(2, searchPattern);
            pstmt.setString(3, searchPattern);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    movies.add(mapResultSetToMovie(rs));
                }
            }
        }
        return movies;
    }

    // Добавить фильм (защищенный от SQL-инъекций)
    public void create(Movie movie) throws SQLException {
        String sql = "INSERT INTO movies (title, year, director, poster_url) VALUES (?, ?, ?, ?)";

        try (PreparedStatement pstmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, movie.getTitle());
            pstmt.setInt(2, movie.getYear());
            pstmt.setString(3, movie.getDirector());
            pstmt.setString(4, movie.getPosterUrl());

            pstmt.executeUpdate();

            try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    movie.setId(generatedKeys.getInt(1));
                }
            }
        }
    }

    // Обновить фильм (защищенный от SQL-инъекций)
    public void update(Movie movie) throws SQLException {
        String sql = "UPDATE movies SET title = ?, year = ?, director = ?, poster_url = ? WHERE id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, movie.getTitle());
            pstmt.setInt(2, movie.getYear());
            pstmt.setString(3, movie.getDirector());
            pstmt.setString(4, movie.getPosterUrl());
            pstmt.setInt(5, movie.getId());

            pstmt.executeUpdate();
        }
    }

    // Удалить фильм (защищенный от SQL-инъекций)
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM movies WHERE id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        }
    }

    // Получить фильм по ID (защищенный от SQL-инъекций)
    public Movie findById(int id) throws SQLException {
        String sql = "SELECT * FROM movies WHERE id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, id);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToMovie(rs);
                }
            }
        }
        return null;
    }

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
