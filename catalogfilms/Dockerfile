# Используем образ с Gradle для сборки
FROM gradle:7.6-jdk11 AS builder

# Рабочая директория
WORKDIR /app

# Копируем файлы для сборки
COPY . .

# Собираем проект
RUN gradle build --no-daemon -x test

# Финальный образ для запуска
FROM eclipse-temurin:11-jre-alpine

# Рабочая директория
WORKDIR /app

# Копируем собранный JAR из стадии builder
COPY --from=builder /app/build/libs/*.jar app.jar

# Копируем статические файлы
COPY frontend /app/frontend

# Открываем порт
EXPOSE 8080

# Команда запуска
CMD ["java", "-jar", "app.jar"]