# Разработка и запуск

Для локальной разработки нужны JDK 21 и Docker с Compose. Gradle Wrapper закреплён на версии 8.8. Все команды выполняются из корня `petsHotel`.

| Задача | Команда |
| --- | --- |
| Запустить PostgreSQL | `docker compose up -d postgres` |
| Запустить приложение локально | `./gradlew bootRun` |
| Собрать исполняемый JAR | `./gradlew bootJar` |
| Запустить интеграционные тесты | `./gradlew test` |
| Запустить приложение и БД в Docker | `docker compose up --build` |
| Остановить сервисы | `docker compose down` |

Профиль `local` используется по умолчанию и подключается к `localhost:5432`. Профиль `docker` использует адрес сервиса `postgres:5432` по умолчанию и поддерживает переменные `SPRING_DATASOURCE_*`. Профиль `test` получает параметры отдельного контейнера PostgreSQL через `@ServiceConnection`.

После запуска приложение доступно на порту 8080. Swagger UI расположен по пути `/swagger-ui.html`, спецификация OpenAPI — `/v3/api-docs`, состояние приложения — `/actuator/health`.

Для проверки приложения целиком выполните `./gradlew build`. Testcontainers 1.20.4 использует версию Docker API, указанную в `src/test/resources/docker-java.properties`. Шрифты в runtime-образе нужны Apache POI для расчёта ширины колонок XLSX.

Для вызовов от имени сотрудника перед запуском задайте `PETSHOTEL_STAFF_LOGIN` и `PETSHOTEL_STAFF_PASSWORD_HASH` (BCrypt). Compose передаёт обе переменные приложению. Пример получения токена и оплаты есть в [README](../README.md).
