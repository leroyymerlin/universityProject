package com.moviecatalog.service;

import com.moviecatalog.dao.MovieDao;
import com.moviecatalog.model.Movie;

import java.util.List;

public class MovieService {
    private final MovieDao movieDao;

    public MovieService(MovieDao movieDao) {
        this.movieDao = movieDao;
    }

    // Получить все фильмы
    public List<Movie> getAllMovies() {
        return movieDao.findAll();
    }

    // Найти фильм по ID
    public Movie getMovieById(int id) {
        return movieDao.findById(id);
    }

    // Поиск фильмов
    public List<Movie> searchMovies(String query) {
        if (query == null || query.trim().isEmpty()) {
            return getAllMovies();
        }
        return movieDao.search(query.trim());
    }

    // Создать фильм
    public boolean createMovie(Movie movie) {
        // Валидация
        if (movie.getTitle() == null || movie.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("Название обязательное");
        }

        return movieDao.create(movie);
    }

    // Обновить фильм
    public boolean updateMovie(Movie movie) {
        try {
            return movieDao.update(movie);
        } catch (Exception e) {
            System.err.println("Не удалось обновить фильм " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // Удалить фильм
    public boolean deleteMovie(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Невалидный ID фильма");
        }

        // Проверить существование фильма
        Movie existing = movieDao.findById(id);
        if (existing == null) {
            return false;
        }

        return movieDao.delete(id);
    }
}