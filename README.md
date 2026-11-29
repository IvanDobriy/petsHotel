# Pet Hotel API

REST API гостиницы для животных на Java 21, Spring Boot 3.3, Spring JDBC и PostgreSQL 16. Gradle 8.8 собирает приложение, Flyway применяет миграции, Apache POI формирует Excel-отчёты. Миграции добавляют демонстрационных питомцев и вольеры.

## Запуск

Для локального запуска укажите JDK 21 в `JAVA_HOME`.

```bash
docker compose up -d postgres
./gradlew bootRun
```

Для запуска приложения и БД в контейнерах:

```bash
docker compose up --build
```

- [Swagger UI](http://localhost:8080/swagger-ui.html)
- [OpenAPI JSON](http://localhost:8080/v3/api-docs)
- [Actuator Health](http://localhost:8080/actuator/health)
- [Actuator Info](http://localhost:8080/actuator/info)

## Pet Hotel API

Все пути в таблице имеют префикс `/api/v1`. Для списков `page` по умолчанию равен 0, `size` равен 20 и принимает значения от 1 до 100.

| Метод | Путь | Операция |
| --- | --- | --- |
| GET | `/pets`, `/pets/{id}` | Список и карточка питомца |
| POST | `/pets` | Создать питомца |
| PUT | `/pets/{id}` | Обновить питомца |
| DELETE | `/pets/{id}` | Удалить питомца при отсутствии связанных броней |
| GET | `/rooms`, `/rooms/{id}` | Список и карточка вольера |
| GET | `/rooms/active?type=COMFORT` | Активные вольеры с необязательным фильтром по типу |
| POST | `/rooms` | Создать вольер |
| PUT | `/rooms/{id}` | Обновить вольер |
| DELETE | `/rooms/{id}` | Деактивировать вольер |
| GET | `/bookings`, `/bookings/{id}` | Список и карточка брони |
| GET | `/bookings/by-pet/{petId}`, `/bookings/by-room/{roomId}` | Список броней питомца или вольера |
| POST | `/bookings` | Создать бронь |
| POST | `/bookings/{id}/confirm` | Подтвердить бронь |
| POST | `/bookings/{id}/check-in` | Заселить питомца |
| POST | `/bookings/{id}/check-out` | Оформить выезд |
| POST | `/bookings/{id}/cancel` | Отменить бронь |
| GET, POST | `/users` | Список и создание пользователей из исходного шаблона |
| GET, PUT, DELETE | `/users/{id}` | Получение, обновление и удаление пользователя |

Примеры запросов. Подставьте идентификаторы из ответов POST и будущие даты бронирования.

```bash
api=http://localhost:8080/api/v1
curl -i -X POST "$api/pets" -H 'Content-Type: application/json' \
  -d '{"ownerName":"Anna","ownerPhone":"+70000000901","name":"Mila","species":"CAT"}'
curl "$api/pets/1"
curl -X PUT "$api/pets/1" -H 'Content-Type: application/json' \
  -d '{"ownerName":"Anna","ownerPhone":"+70000000001","name":"Mila","species":"CAT","notes":"Dry food"}'
curl -i -X DELETE "$api/pets/3"
curl -i -X POST "$api/rooms" -H 'Content-Type: application/json' \
  -d '{"code":"D-01","type":"COMFORT","capacity":2,"dailyPrice":1500.00}'
curl "$api/rooms/active?type=COMFORT"
curl -i -X POST "$api/bookings" -H 'Content-Type: application/json' \
  -d '{"petId":1,"roomId":1,"checkIn":"2027-01-10","checkOut":"2027-01-13"}'
curl -X POST "$api/bookings/1/confirm"
curl -X POST "$api/bookings/1/check-in"
curl -X POST "$api/bookings/1/check-out"
# Для другой брони в статусе CREATED или CONFIRMED:
curl -X POST "$api/bookings/2/cancel"
```

### Правила бронирования

```text
CREATED ------- confirm ------> CONFIRMED ---- check-in ----> CHECKED_IN
   |                                |                             |
 cancel                           cancel                      check-out
   |                                |                             |
   +----------> CANCELLED <---------+                        CHECKED_OUT
```

- `checkIn` начинается сегодня или позже, `checkOut` строго позже `checkIn`. День выезда можно использовать как первый день следующей брони.
- Один активный интервал занимает весь вольер. Сервер фиксирует стоимость при создании как дневной тариф, умноженный на число ночей.
- Недопустимый переход или пересечение дат дают HTTP 409. Повторный POST брони с теми же датами до выезда или отмены возвращает, например:

```json
{
  "timestamp": "2027-01-09T12:00:00Z",
  "status": 409,
  "message": "Room is already booked for these dates",
  "path": "/api/v1/bookings",
  "fieldErrors": {}
}
```

## Отчёты

Префикс — `/api/v1/reports`. Каждый запрос принимает `from` и `to` в формате `YYYY-MM-DD`. Период `[from, to)` включает начало и исключает конец. Ночи считаются внутри периода, а выручка включает полную стоимость пересекающихся броней по правилам отчёта.

| GET | Отчёт | Формат по умолчанию |
| --- | --- | --- |
| `/occupancy` | Загрузка по ночам | XLSX |
| `/revenue` | Выручка по типам вольеров | XLSX |
| `/pets/{petId}/history` | История броней питомца | XLSX |
| `/bookings/status-summary` | Сводка по статусам | XLSX |
| `/rooms/utilization?page=0&size=20` | Использование вольеров по страницам | XLSX |

```bash
curl -OJ 'http://localhost:8080/api/v1/reports/occupancy?from=2027-01-01&to=2027-02-01'
curl 'http://localhost:8080/api/v1/reports/revenue?from=2027-01-01&to=2027-02-01&format=json'
curl -H 'Accept: application/json' \
  'http://localhost:8080/api/v1/reports/rooms/utilization?from=2027-01-01&to=2027-02-01&page=0&size=20'
```

Явный `format=json` или `format=xlsx` выбирает представление. Если оно исключено заголовком `Accept`, сервер возвращает 406. Без явного формата заголовок `Accept: application/json` выбирает JSON. Неизвестный формат или период с `to <= from` возвращает 400 с `fieldErrors`.

| Лист XLSX | Колонки |
| --- | --- |
| Occupancy | From, To, Total rooms, Total room-nights, Booked room-nights, Occupancy % |
| Revenue | From, To, Total revenue |
| Revenue by type | Room type, Bookings count, Revenue |
| StatusSummary | From, To, Status, Count. Последняя строка — TOTAL |
| RoomUtilization | Room ID, Code, Type, Bookings count, Booked nights, Revenue, Utilization % |
| PetHistory | Pet ID, Pet name, From, To, Total spent |
| PetHistory Bookings | Booking ID, Room code, Check-in, Check-out, Status, Total price |

Книги Revenue и PetHistory содержат по два листа. Заголовок листа расположен в строке 1, названия колонок — в строке 3, данные начинаются со строки 4.

## Проверка

```bash
./gradlew build
docker compose config --quiet
```

Для интеграционных тестов нужен запущенный Docker. Тесты запускают отдельный PostgreSQL 16.
