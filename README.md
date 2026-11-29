# Danilchenko API

Пример REST API для пользователей на Java 21, Spring Boot 3.3 и Spring JDBC. Flyway создаёт таблицу и добавляет двух демонстрационных пользователей при первом запуске.

## Локальный запуск

Установите JDK 21 и Docker с плагином Compose. Укажите JDK 21 в `JAVA_HOME`.

```bash
docker compose up -d postgres
./gradlew bootRun
```

Профиль `local` подключается к PostgreSQL на `localhost:5432`.

## Запуск в Docker

```bash
docker compose up --build
```

Приложение использует профиль `docker` и запускается после успешной проверки PostgreSQL. Данные сохраняются в томе `postgres-data`.

## API

```bash
curl 'http://localhost:8080/api/v1/users?page=0&size=20'
curl http://localhost:8080/api/v1/users/1
curl -i -X POST http://localhost:8080/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{"email":"olga@example.com","name":"Olga"}'
curl -X PUT http://localhost:8080/api/v1/users/3 \
  -H 'Content-Type: application/json' \
  -d '{"email":"olga@example.com","name":"Olga Ivanova"}'
curl -i -X DELETE http://localhost:8080/api/v1/users/3
```

Для PUT и DELETE используйте идентификатор из заголовка `Location`, который вернул POST. На новой базе первый созданный через API пользователь получает ID 3. Нумерация страниц начинается с 0, допустимый размер страницы — от 1 до 100.

- [Swagger UI](http://localhost:8080/swagger-ui.html)
- [OpenAPI JSON](http://localhost:8080/v3/api-docs)
- [Actuator Health](http://localhost:8080/actuator/health) и [Actuator Info](http://localhost:8080/actuator/info)

## Тесты

```bash
./gradlew test
```

Интеграционные тесты используют профиль `test` и отдельный PostgreSQL 16 через Testcontainers. Для запуска нужен доступ к Docker.
