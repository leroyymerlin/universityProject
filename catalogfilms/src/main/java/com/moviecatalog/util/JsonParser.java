package com.moviecatalog.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.moviecatalog.model.Movie;

import java.io.IOException;
import java.util.Map;

public class JsonParser {
    private final ObjectMapper objectMapper;

    public JsonParser() {
        this.objectMapper = new ObjectMapper();
        // Настройка для обработки дат
        objectMapper.findAndRegisterModules();
    }

    // Парсить JSON в объект
    public Movie fromJson(String json, Class<Movie> clazz) {
        System.out.println("Parsing JSON: " + json);

        Movie movie = new Movie();
        try {
            // Убираем фигурные скобки
            json = json.trim();
            if (json.startsWith("{") && json.endsWith("}")) {
                json = json.substring(1, json.length() - 1);
            }

            // Разделяем на пары
            String[] pairs = json.split(",");
            for (String pair : pairs) {
                pair = pair.trim();
                int colonIndex = pair.indexOf(":");
                if (colonIndex > 0) {
                    String key = pair.substring(0, colonIndex).trim();
                    String value = pair.substring(colonIndex + 1).trim();

                    // Убираем кавычки
                    if (key.startsWith("\"") && key.endsWith("\"")) {
                        key = key.substring(1, key.length() - 1);
                    }

                    // Убираем кавычки у значения
                    if (value.startsWith("\"") && value.endsWith("\"")) {
                        value = value.substring(1, value.length() - 1);
                    }

                    switch (key) {
                        case "id":
                            try {
                                movie.setId(Integer.parseInt(value));
                            } catch (NumberFormatException e) {
                                // игнорируем
                            }
                            break;
                        case "title":
                            movie.setTitle(value);
                            break;
                        case "year":
                            try {
                                movie.setYear(Integer.parseInt(value));
                            } catch (NumberFormatException e) {
                                movie.setYear(0);
                            }
                            break;
                        case "director":
                            movie.setDirector(value);
                            break;
                        case "posterUrl":
                            movie.setPosterUrl(value);
                            break;
                    }
                }
            }
            return movie;

        } catch (Exception e) {
            System.err.println("Ошибка парсинга: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    // Преобразовать объект в JSON
    public String toJson(Object object) {
        try {
            return objectMapper.writeValueAsString(object);
        } catch (JsonProcessingException e) {
            System.err.println("Ошибка при конвертации в JSON " + e.getMessage());
            return "{}";
        }
    }
}
