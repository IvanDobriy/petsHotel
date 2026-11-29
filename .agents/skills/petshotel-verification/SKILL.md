---
name: petshotel-verification
description: Собирайте, запускайте и проверяйте petsHotel через Gradle, Testcontainers или Docker Compose. Используйте для диагностики проблем сборки, профилей Spring и запуска PostgreSQL.
---

# Проверка сборки и запуска petsHotel

- Сверьте `JAVA_HOME` с JDK 21 и используйте `./gradlew` из корня проекта. Для проверки упаковки запустите `./gradlew bootJar`, для интеграционной проверки — `./gradlew test`.
- При сбое интеграционных тестов посмотрите отчёт в `build/reports/tests/test/index.html`. Если Testcontainers не запустился, проверьте доступ к Docker и возможность загрузить образы. Профиль `test` получает параметры PostgreSQL от `@ServiceConnection`.
- После правок инфраструктуры проверьте `docker compose config --quiet`. Для полной проверки соберите образ, запустите сервисы через Compose и дождитесь готовности обоих. Проверьте `/actuator/health` и запрос к `/api/v1/services`. Если сервисы не готовы, изучите `docker compose ps` и `docker compose logs`.
- Перед запуском посмотрите, работают ли сервисы проекта. Если запускали стек только для проверки, остановите его командой `docker compose down`. Данные PostgreSQL хранятся в отдельном томе. Подробности профилей и команд есть в [memory bank](../../../memory-bank/development.md).
