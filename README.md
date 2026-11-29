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

Пример создания питомца с владельцем и бронирования приведён в разделе «Сквозной пример».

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

## Владельцы, услуги и кошельки

Учётная запись владельца создаётся вместе с карточкой и пустым кошельком. Для входа используется email владельца. Сотрудник использует отдельный логин, который задаётся при запуске. API возвращает Bearer-токен на один час. В Swagger UI вставьте токен в **Authorize**.

Перед запуском задайте переменные сотрудника. Команда `htpasswd` интерактивно запросит пароль и выдаст BCrypt-хеш.

```bash
export PETSHOTEL_STAFF_LOGIN=hotel-staff
export PETSHOTEL_STAFF_PASSWORD_HASH="$(htpasswd -nBC 12 "$PETSHOTEL_STAFF_LOGIN" | cut -d: -f2-)"
```

Compose передаёт эти переменные приложению. Без них вход сотрудника недоступен. При использовании вне localhost передавайте токены и пароли через HTTPS.

| Метод | Путь | Доступ и операция |
| --- | --- | --- |
| POST | `/auth/token` | Получить токен по `role`, `login` и `password` |
| POST | `/owners` | Сотрудник создаёт владельца, учётную запись и кошелёк |
| GET | `/owners/{ownerId}` | Сотрудник читает карточку владельца |
| PUT | `/pets/{id}/owner` | Сотрудник привязывает питомца, у которого ещё нет владельца |
| GET | `/services` | Список доступных услуг |
| POST, PUT | `/services`, `/services/{id}` | Сотрудник создаёт и меняет услуги |
| GET | `/owners/{ownerId}/wallet` | Владелец своего кошелька или сотрудник получает баланс |
| GET | `/owners/{ownerId}/wallet/transactions` | Владелец своего кошелька или сотрудник читает журнал |
| POST | `/owners/{ownerId}/wallet/top-ups` | Сотрудник регистрирует пополнение |
| POST | `/owners/{ownerId}/wallet/payments` | Владелец оплачивает услугу своего питомца |
| POST | `/owners/{ownerId}/wallet/payments/{paymentId}/refunds` | Сотрудник возвращает указанную сумму или весь остаток |
| GET | `/bookings/{id}/status-history`, `/bookings/{id}/payments` | Владелец питомца или сотрудник читает историю своей брони |

Новые питомцы создаются с `ownerId`. При создании имя и телефон берутся из карточки владельца. Питомцы из V1–V7 сохраняют старые контактные данные и могут быть привязаны сотрудником. Создание и изменение брони доступны сотруднику. При отмене можно передать `{"reason":"…"}`; возврат оформляется отдельно. Просмотр питомцев и сводные отчёты доступны сотруднику. Список вольеров и каталог услуг доступны без токена.

Для денежных POST-запросов передавайте `Idempotency-Key`. Повтор с теми же параметрами вернёт исходную операцию, включая баланс сразу после неё. Повтор с другими параметрами вернёт 409. Цена услуги берётся из каталога и сохраняется в журнале. По умолчанию кошелёк создаётся в RUB; можно указать другую валюту при создании владельца. Пополнение регистрирует сотрудник, шлюз внешних платежей не подключён.

### Сквозной пример

Для разбора ответов понадобится `jq`. Используйте свободные email и даты в тестовой базе.

```bash
api=http://localhost:8080/api/v1
read -rsp 'Пароль сотрудника: ' STAFF_PASSWORD; echo
read -rsp 'Пароль нового владельца (от 12 символов): ' OWNER_PASSWORD; echo
login() {
  jq -nc --arg role "$1" --arg login "$2" --arg password "$3" '{role:$role,login:$login,password:$password}' |
    curl -fsS -H 'Content-Type: application/json' -d @- "$api/auth/token" | jq -er .token
}
STAFF_TOKEN=$(login STAFF "$PETSHOTEL_STAFF_LOGIN" "$STAFF_PASSWORD")
staff=(-H "Authorization: Bearer $STAFF_TOKEN" -H 'Content-Type: application/json')

email=owner-demo@example.test
owner=$(jq -nc --arg email "$email" --arg password "$OWNER_PASSWORD" \
  '{name:"Anna",phone:"+79990000421",email:$email,password:$password}' |
  curl -fsS "${staff[@]}" -d @- "$api/owners" | jq -er .id)
OWNER_TOKEN=$(login OWNER "$email" "$OWNER_PASSWORD")
buyer=(-H "Authorization: Bearer $OWNER_TOKEN" -H 'Content-Type: application/json')
unset STAFF_PASSWORD OWNER_PASSWORD

pet=$(curl -fsS "${staff[@]}" -d "{\"ownerId\":$owner,\"name\":\"Mila\",\"species\":\"CAT\"}" "$api/pets" | jq -er .id)
# Для существующего непривязанного питомца вместо создания:
# curl -fsS "${staff[@]}" -X PUT -d "{\"ownerId\":$owner}" "$api/pets/1/owner"

service=$(curl -fsS "${staff[@]}" -d \
  '{"name":"Уход","description":"Уход во время проживания","price":250,"currency":"RUB","active":true,"bookingRequired":true}' \
  "$api/services" | jq -er .id)
curl -fsS "$api/services"

check_in=$(date -I -d '+2 days')
check_out=$(date -I -d '+4 days')
booking=$(jq -nc --argjson pet "$pet" --arg from "$check_in" --arg to "$check_out" \
  '{petId:$pet,roomId:1,checkIn:$from,checkOut:$to}' |
  curl -fsS "${staff[@]}" -d @- "$api/bookings" | jq -er .id)
curl -fsS "${staff[@]}" -X POST "$api/bookings/$booking/confirm"

wallet="$api/owners/$owner/wallet"
curl -fsS "${staff[@]}" -H 'Idempotency-Key: demo-credit-1' -d '{"amount":1000}' "$wallet/top-ups"
payment=$(jq -nc --argjson pet "$pet" --argjson service "$service" --argjson booking "$booking" \
  '{petId:$pet,serviceId:$service,bookingId:$booking}' |
  curl -fsS "${buyer[@]}" -H 'Idempotency-Key: demo-pay-1' -d @- "$wallet/payments" | jq -er .id)
curl -fsS "${staff[@]}" -H 'Idempotency-Key: demo-refund-1' -d '{"amount":75}' "$wallet/payments/$payment/refunds"
curl -fsS "${buyer[@]}" "$wallet"
curl -fsS "${buyer[@]}" "$wallet/transactions?page=0&size=20"
curl -fsS "${buyer[@]}" "$api/bookings/$booking/status-history"
curl -fsS "${buyer[@]}" "$api/bookings/$booking/payments"
```

## Отчёты

Префикс — `/api/v1/reports`. Сводные отчёты ниже принимают `from` и `to` в формате `YYYY-MM-DD`. Период `[from, to)` включает начало и исключает конец. Ночи считаются внутри периода, а выручка включает полную стоимость пересекающихся броней по правилам отчёта.

| GET | Отчёт | Формат по умолчанию |
| --- | --- | --- |
| `/occupancy` | Загрузка по ночам | XLSX |
| `/revenue` | Выручка по типам вольеров | XLSX |
| `/pets/{petId}/history` | История броней питомца | XLSX |
| `/bookings/status-summary` | Сводка по статусам | XLSX |
| `/rooms/utilization?page=0&size=20` | Использование вольеров по страницам | XLSX |

```bash
curl -H "Authorization: Bearer $STAFF_TOKEN" -OJ 'http://localhost:8080/api/v1/reports/occupancy?from=2027-01-01&to=2027-02-01'
curl -H "Authorization: Bearer $STAFF_TOKEN" 'http://localhost:8080/api/v1/reports/revenue?from=2027-01-01&to=2027-02-01&format=json'
curl -H "Authorization: Bearer $STAFF_TOKEN" -H 'Accept: application/json' \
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

### Хронология бронирования и оплат

`GET /api/v1/reports/bookings/{bookingId}/timeline` объединяет переходы статуса, оплаты услуг и возвраты. Сотрудник может открыть любую бронь. Владелец может открыть бронь своего питомца.

Передайте `from` и `to` как дату и время с часовым поясом. Отчёт включает события в момент `from` и исключает события в момент `to`. Даты проживания отображаются отдельно. При совпадении времени переход статуса показывается первым, затем операции кошелька в порядке их ID.

```bash
booking=1
from='2026-11-01T15:00:00+03:00'
to='2026-11-01T16:00:00+03:00'
timeline="http://localhost:8080/api/v1/reports/bookings/$booking/timeline"

curl -fsS -G -H "Authorization: Bearer $STAFF_TOKEN" \
  --data-urlencode "from=$from" --data-urlencode "to=$to" --data-urlencode 'format=json' "$timeline"
curl -fsS -G -OJ -H "Authorization: Bearer $STAFF_TOKEN" \
  --data-urlencode "from=$from" --data-urlencode "to=$to" "$timeline"
```

Вместо `format=json` можно передать `Accept: application/json`. XLSX содержит листы `Summary` и `Timeline`. Время событий показано в UTC; суммы записаны числом. Известные валюты сохраняются в сводке за период даже при нулевых оборотах. Если у брони вообще не было оплат услуг, списки валютных итогов пусты.

Сводка показывает отдельно оплачено, возвращено и разницу по каждой валюте за период и за всю историю. Возврат учитывается по времени зачисления и показывает ID исходной оплаты. Если списание 250,00 RUB произошло раньше периода, а в периоде был возврат 75,00 RUB, разница за период составит −75,00 RUB, а по всей брони — 175,00 RUB. Стоимость проживания отображается отдельно. История статусов помечена как `FROM_CREATION`, `PARTIAL` либо `NO_EVENTS`.

### История услуг и кошелька владельца

Успешная оплата создаёт заказ в статусе `PAID`. Сотрудник может принять его (`ACCEPTED`) или отменить (`CANCELLED`) с причиной. Заказ в статусе `ACCEPTED` также можно отменить. При принятии и отмене баланс фиксируется в журнале. Для возврата сотрудник вызывает отдельный API кошелька.

| Метод | Путь от `/api/v1` | Доступ |
| --- | --- | --- |
| GET | `/owners/{ownerId}/service-orders`, `/owners/{ownerId}/service-orders/{id}` | Владелец заказа или сотрудник |
| POST | `/owners/{ownerId}/service-orders/{id}/accept` | Сотрудник принимает заказ |
| POST | `/owners/{ownerId}/service-orders/{id}/cancel` | Сотрудник отменяет заказ с телом `{"reason":"..."}` |
| GET | `/reports/owners/{ownerId}/wallet-timeline` | Владелец кошелька или сотрудник |

Пример после оплаты из сквозного сценария. Укажите период, который включает нужные события.

```bash
orders="$api/owners/$owner/service-orders"
order=$(curl -fsS "${buyer[@]}" "$orders" | jq -er --argjson payment "$payment" \
  '.content[] | select(.paymentId == $payment) | .id')
curl -fsS "${staff[@]}" -X POST "$orders/$order/accept"
curl -fsS "${staff[@]}" -d '{"reason":"Изменились планы"}' "$orders/$order/cancel"

report="$api/reports/owners/$owner/wallet-timeline"
from='2026-11-01T00:00:00+03:00'
to='2026-12-01T00:00:00+03:00'
curl -fsS -G "${buyer[@]}" --data-urlencode "from=$from" --data-urlencode "to=$to" \
  --data-urlencode 'format=json' "$report"
curl -fsS -G -OJ "${buyer[@]}" --data-urlencode "from=$from" --data-urlencode "to=$to" "$report"
```

Период `[from, to)` включает начало и исключает конец. XLSX содержит листы «Сводка» с остатками и оборотами, «Услуги» со статусами услуг на конец периода и «Хронология» с событиями и балансом в UTC. Возврат учитывается по дате зачисления и ссылается на исходную оплату. У платежей до V12 без журнала услуг статус за период указан как `UNKNOWN`.

## Обновление базы

При запуске Flyway применяет V11 и удаляет таблицу `users` вместе с её данными. Владельцы и их учётные записи хранятся в `owners` и `owner_accounts`.

## Проверка

```bash
./gradlew build
docker compose config --quiet
```

Для интеграционных тестов нужен запущенный Docker. Тесты запускают отдельный PostgreSQL 16.
