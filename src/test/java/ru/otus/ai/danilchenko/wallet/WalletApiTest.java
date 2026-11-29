package ru.otus.ai.danilchenko.wallet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class WalletApiTest {
    private static final String API = "/api/v1";
    private static final String PASSWORD = "integration-password";
    private static final String STAFF_HASH = new BCryptPasswordEncoder(4).encode(PASSWORD);

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void credentials(DynamicPropertyRegistry properties) {
        properties.add("PETSHOTEL_STAFF_LOGIN", () -> "test-staff");
        properties.add("PETSHOTEL_STAFF_PASSWORD_HASH", () -> STAFF_HASH);
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;

    @Test
    void auditsStatusChangesPaymentsAndRefunds() throws Exception {
        var staff = login("STAFF", "test-staff");
        long owner = owner(staff, "flow");
        long other = owner(staff, "other");
        var buyer = login("OWNER", "flow@example.test");
        var otherToken = login("OWNER", "other@example.test");
        String wallet = "/owners/" + owner + "/wallet";

        mvc.perform(get(API + wallet)).andExpect(status().isUnauthorized());
        perform(get(API + wallet), otherToken).andExpect(status().isForbidden());
        call(post(API + wallet + "/top-ups"), buyer, "unauthorized", """
                {"amount":200}
                """).andExpect(status().isForbidden());
        call(post(API + "/pets"), staff, null, """
                {"name":"Unlinked","species":"DOG"}
                """).andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.ownerId").exists());
        call(put(API + "/pets/1/owner"), staff, null, """
                {"ownerId":%d}
                """.formatted(owner)).andExpect(status().isOk()).andExpect(jsonPath("$.ownerId").value(owner));
        call(put(API + "/pets/1/owner"), staff, null, """
                {"ownerId":%d}
                """.formatted(other)).andExpect(status().isConflict());
        long pet = pet(staff, owner, "Fido");
        long otherPet = pet(staff, other, "Other Fido");
        long bookedService = service(staff, "Walk", true);
        long standalone = service(staff, "Groom", false);
        mvc.perform(get(API + "/services")).andExpect(status().isOk());

        var date = LocalDate.now().plusDays(2);
        long booking = id(call(post(API + "/bookings"), staff, null, """
                {"petId":%d,"roomId":1,"checkIn":"%s","checkOut":"%s"}
                """.formatted(pet, date, date.plusDays(2))).andExpect(status().isCreated()));
        String bookingUrl = API + "/bookings/" + booking;
        perform(post(bookingUrl + "/check-in"), staff).andExpect(status().isConflict());
        perform(post(bookingUrl + "/confirm"), buyer).andExpect(status().isForbidden());
        perform(post(bookingUrl + "/confirm"), staff).andExpect(status().isOk());
        call(post(bookingUrl + "/cancel"), staff, null, """
                {"reason":"Owner changed plans"}
                """).andExpect(status().isOk());
        perform(get(bookingUrl + "/status-history"), buyer).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].newStatus").value("CREATED"))
                .andExpect(jsonPath("$[1].previousStatus").value("CREATED"))
                .andExpect(jsonPath("$[2].actorId").value("test-staff"))
                .andExpect(jsonPath("$[2].reason").value("Owner changed plans"));
        perform(get(bookingUrl + "/status-history"), otherToken).andExpect(status().isForbidden());

        var noBooking = payment(standalone, pet, null);
        call(post(API + wallet + "/payments"), buyer, "first", noBooking).andExpect(status().isConflict());
        call(post(API + wallet + "/top-ups"), staff, "top", """
                {"amount":300}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.balanceAfter").value(300))
                .andExpect(jsonPath("$.actorRole").value("STAFF"));
        call(post(API + wallet + "/payments"), buyer, "needs-booking", payment(bookedService, pet, null))
                .andExpect(status().isBadRequest());
        call(post(API + wallet + "/payments"), buyer, "wrong-pet", payment(standalone, otherPet, null))
                .andExpect(status().isForbidden());
        call(post(API + wallet + "/payments"), buyer, "first", noBooking).andExpect(status().isOk());
        String booked = payment(bookedService, pet, booking);
        long paid = id(call(post(API + wallet + "/payments"), buyer, "booked", booked)
                .andExpect(status().isOk()).andExpect(jsonPath("$.balanceAfter").value(100))
                .andExpect(jsonPath("$.actorId").value(Long.toString(owner))));
        call(put(API + "/services/" + bookedService), staff, null, """
                {"name":"New walk","description":"Edited","price":250,"currency":"RUB","active":false,"bookingRequired":true}
                """).andExpect(status().isOk());
        assertThat(id(call(post(API + wallet + "/payments"), buyer, "booked", booked)
                .andExpect(status().isOk()).andExpect(jsonPath("$.serviceName").value("Walk")))).isEqualTo(paid);
        call(post(API + wallet + "/payments"), buyer, "booked", noBooking).andExpect(status().isConflict());

        String refunds = API + wallet + "/payments/" + paid + "/refunds";
        call(post(refunds), staff, "part", """
                {"amount":30}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.balanceAfter").value(130));
        call(post(refunds), staff, "too-much", """
                {"amount":71}
                """).andExpect(status().isConflict());
        perform(post(refunds).header("Idempotency-Key", "rest"), staff).andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(70)).andExpect(jsonPath("$.balanceAfter").value(200));
        perform(post(refunds).header("Idempotency-Key", "rest"), staff).andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(70));
        perform(get(bookingUrl + "/payments"), buyer).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3)).andExpect(jsonPath("$[1].paymentId").value(paid));
        perform(get(bookingUrl + "/payments"), otherToken).andExpect(status().isForbidden());
        perform(get(API + wallet + "/transactions").param("size", "2"), buyer).andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2)).andExpect(jsonPath("$.totalElements").value(5));
    }

    @Test
    void serializesConcurrentChargesAndRefunds() throws Exception {
        var staff = login("STAFF", "test-staff");
        long owner = owner(staff, "race");
        var token = login("OWNER", "race@example.test");
        long pet = pet(staff, owner, "Race Pet");
        long service = service(staff, "Race Service", false);
        String wallet = API + "/owners/" + owner + "/wallet";
        call(post(wallet + "/top-ups"), staff, "fund", """
                {"amount":100}
                """).andExpect(status().isOk());
        String body = payment(service, pet, null);

        var purchases = race(
                () -> call(post(wallet + "/payments"), token, "first", body),
                () -> call(post(wallet + "/payments"), token, "second", body));
        assertThat(purchases).containsExactlyInAnyOrder(200, 409);
        String result = perform(get(wallet + "/transactions"), token).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long payment = json.readTree(result).path("content").get(0).path("id").asLong();
        perform(get(wallet), token).andExpect(jsonPath("$.balance").value(0));

        var refunds = race(
                () -> call(post(wallet + "/payments/" + payment + "/refunds"), staff, "return-one", "{\"amount\":60}"),
                () -> call(post(wallet + "/payments/" + payment + "/refunds"), staff, "return-two", "{\"amount\":60}"));
        assertThat(refunds).containsExactlyInAnyOrder(200, 409);
        perform(get(wallet), token).andExpect(jsonPath("$.balance").value(60));
    }

    @Test
    void migratesExistingPetsAndBookingsWithoutInventingHistory() {
        String schema = "legacy_upgrade";
        Flyway.configure().dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .schemas(schema).target("7").load().migrate();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM legacy_upgrade.users", Long.class)).isEqualTo(2);
        jdbc.update("""
                INSERT INTO legacy_upgrade.bookings(pet_id, room_id, check_in, check_out, status, total_price)
                VALUES (1, 1, DATE '2026-01-01', DATE '2026-01-02', 'CHECKED_OUT', 900)
                """);
        Flyway.configure().dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .schemas(schema).load().migrate();

        assertThat(jdbc.queryForObject("SELECT to_regclass('legacy_upgrade.users')::text", String.class)).isNull();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM legacy_upgrade.pets WHERE owner_id IS NULL", Long.class))
                .isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT owner_name FROM legacy_upgrade.pets WHERE id = 1", String.class))
                .isEqualTo("Anna");
        assertThat(jdbc.queryForObject("SELECT status FROM legacy_upgrade.bookings WHERE id = 1", String.class))
                .isEqualTo("CHECKED_OUT");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM legacy_upgrade.booking_status_events", Long.class)).isZero();
    }

    @Test
    void reportsChronologyAndRefundsAcrossPeriodBoundaries() throws Exception {
        var staff = login("STAFF", "test-staff");
        long owner = owner(staff, "timeline");
        owner(staff, "another-timeline");
        var buyer = login("OWNER", "timeline@example.test");
        var stranger = login("OWNER", "another-timeline@example.test");
        long pet = pet(staff, owner, "Timeline Pet");
        long service = id(call(post(API + "/services"), staff, null, """
                {"name":"Walk at purchase","description":"Test","price":250,"currency":"RUB",
                 "active":true,"bookingRequired":true}
                """).andExpect(status().isCreated()));
        var date = LocalDate.now().plusDays(10);
        long booking = id(call(post(API + "/bookings"), staff, null, """
                {"petId":%d,"roomId":1,"checkIn":"%s","checkOut":"%s"}
                """.formatted(pet, date, date.plusDays(1))).andExpect(status().isCreated()));
        String bookingUrl = API + "/bookings/" + booking;
        String wallet = API + "/owners/" + owner + "/wallet";
        perform(post(bookingUrl + "/confirm"), staff).andExpect(status().isOk());
        call(post(wallet + "/top-ups"), staff, "timeline-fund", """
                {"amount":500}
                """).andExpect(status().isOk());
        long payment = id(call(post(wallet + "/payments"), buyer, "timeline-pay", payment(service, pet, booking))
                .andExpect(status().isOk()));
        call(post(bookingUrl + "/cancel"), staff, null, """
                {"reason":"Change of plans"}
                """).andExpect(status().isOk());
        long refund = id(call(post(wallet + "/payments/" + payment + "/refunds"), staff, "timeline-return", """
                {"amount":75}
                """).andExpect(status().isOk()));
        call(put(API + "/services/" + service), staff, null, """
                {"name":"New name","description":"Edited","price":400,"currency":"RUB",
                 "active":true,"bookingRequired":true}
                """).andExpect(status().isOk());

        // Set deterministic timestamps to test timezone conversion and exact endpoint boundaries.
        jdbc.update("""
                UPDATE booking_status_events SET created_at = CASE new_status
                    WHEN 'CREATED' THEN TIMESTAMPTZ '2026-11-01 09:00:00+00'
                    WHEN 'CONFIRMED' THEN TIMESTAMPTZ '2026-11-01 10:00:00+00'
                    ELSE TIMESTAMPTZ '2026-11-01 12:00:00+00' END
                WHERE booking_id = ?
                """, booking);
        jdbc.update("UPDATE wallet_transactions SET created_at = TIMESTAMPTZ '2026-11-01 11:00:00+00' WHERE id = ?", payment);
        jdbc.update("UPDATE wallet_transactions SET created_at = TIMESTAMPTZ '2026-11-01 12:00:00+00' WHERE id = ?", refund);

        String path = API + "/reports/bookings/" + booking + "/timeline";
        String start = "2026-11-01T15:00:00+03:00";
        String end = "2026-11-01T16:00:00+03:00";
        var data = response(perform(timeline(path, start, end).param("format", "json"), buyer)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.booking.currentStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.statusHistory").value("FROM_CREATION"))
                .andExpect(jsonPath("$.from").value("2026-11-01T12:00:00Z"))
                .andExpect(jsonPath("$.periodTotals[0].paid").value(0))
                .andExpect(jsonPath("$.periodTotals[0].refunded").value(75))
                .andExpect(jsonPath("$.periodTotals[0].net").value(-75))
                .andExpect(jsonPath("$.lifetimeTotals[0].paid").value(250))
                .andExpect(jsonPath("$.lifetimeTotals[0].refunded").value(75))
                .andExpect(jsonPath("$.lifetimeTotals[0].net").value(175))
                .andExpect(jsonPath("$.events.length()").value(2))
                .andExpect(jsonPath("$.events[0].type").value("STATUS_CHANGE"))
                .andExpect(jsonPath("$.events[0].reason").value("Change of plans"))
                .andExpect(jsonPath("$.events[1].type").value("REFUND"))
                .andExpect(jsonPath("$.events[1].paymentId").value(payment))
                .andExpect(jsonPath("$.events[1].serviceName").value("Walk at purchase")));

        var download = perform(timeline(path, start, end), buyer).andExpect(status().isOk())
                .andExpect(content().contentType(ru.otus.ai.danilchenko.report.ReportController.XLSX))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"booking-timeline-" + booking
                        + "-2026-11-01T120000Z-2026-11-01T130000Z.xlsx\""))
                .andReturn().getResponse().getContentAsByteArray();
        try (var book = new org.apache.poi.xssf.usermodel.XSSFWorkbook(new java.io.ByteArrayInputStream(download))) {
            assertThat(book.getNumberOfSheets()).isEqualTo(2);
            var summary = book.getSheet("Summary");
            var events = book.getSheet("Timeline");
            assertThat(summary.getRow(15).getCell(4).getNumericCellValue())
                    .isEqualTo(data.path("periodTotals").get(0).path("net").asDouble());
            assertThat(summary.getRow(16).getCell(4).getNumericCellValue())
                    .isEqualTo(data.path("lifetimeTotals").get(0).path("net").asDouble());
            for (int row = 0; row < 2; row++) {
                var event = data.path("events").get(row);
                assertThat(events.getRow(3 + row).getCell(0).getStringCellValue()).isEqualTo(event.path("timestamp").asText());
                assertThat(events.getRow(3 + row).getCell(1).getStringCellValue()).isEqualTo(event.path("type").asText());
            }
            assertThat(events.getRow(4).getCell(12).getNumericCellValue()).isEqualTo(75);
            assertThat(events.getRow(4).getCell(14).getStringCellValue()).isEqualTo(Long.toString(payment));
        }

        perform(timeline(path, "2026-11-01T11:00:00Z", start).accept(MediaType.APPLICATION_JSON), staff)
                .andExpect(status().isOk()).andExpect(jsonPath("$.events.length()").value(1))
                .andExpect(jsonPath("$.events[0].sourceId").value(payment));
        perform(timeline(path, end, "2026-11-01T18:00:00+03:00").param("format", "json"), buyer)
                .andExpect(status().isOk()).andExpect(jsonPath("$.events.length()").value(0))
                .andExpect(jsonPath("$.periodTotals[0].net").value(0))
                .andExpect(jsonPath("$.lifetimeTotals[0].net").value(175));
        perform(timeline(path, start, start), buyer).andExpect(status().isBadRequest());
        perform(timeline(path, "2026-11-01T12:00:00", end), buyer).andExpect(status().isBadRequest());
        perform(timeline(path, start, end), stranger).andExpect(status().isForbidden());
        perform(timeline(path, start, end), null).andExpect(status().isUnauthorized());
        perform(timeline(API + "/reports/bookings/999999/timeline", start, end), staff)
                .andExpect(status().isNotFound());
        perform(get(API + "/reports/occupancy").param("from", "2026-11-01").param("to", "2026-11-02"), buyer)
                .andExpect(status().isForbidden());
    }

    @Test
    void distinguishesLegacyBookingsWithoutSyntheticEvents() throws Exception {
        var staff = login("STAFF", "test-staff");
        long booking = jdbc.queryForObject("""
                INSERT INTO bookings(pet_id, room_id, check_in, check_out, status, total_price)
                VALUES (2, 1, DATE '2020-01-01', DATE '2020-01-02', 'CREATED', 900) RETURNING id
                """, Long.class);
        String path = API + "/reports/bookings/" + booking + "/timeline";
        String from = Instant.now().minusSeconds(60).toString();
        String to = Instant.now().plusSeconds(60).toString();
        perform(timeline(path, from, to).param("format", "json"), staff).andExpect(status().isOk())
                .andExpect(jsonPath("$.statusHistory").value("NO_EVENTS"))
                .andExpect(jsonPath("$.events.length()").value(0))
                .andExpect(jsonPath("$.lifetimeTotals.length()").value(0));
        perform(post(API + "/bookings/" + booking + "/confirm"), staff).andExpect(status().isOk());
        perform(timeline(path, from, to).param("format", "json"), staff).andExpect(status().isOk())
                .andExpect(jsonPath("$.statusHistory").value("PARTIAL"))
                .andExpect(jsonPath("$.events.length()").value(1))
                .andExpect(jsonPath("$.events[0].newStatus").value("CONFIRMED"));
    }

    @Test
    void reportsServiceActionsAndWalletBalancesForTheOwner() throws Exception {
        var staff = login("STAFF", "test-staff");
        long owner = owner(staff, "wallet-report");
        owner(staff, "wallet-report-other");
        var buyer = login("OWNER", "wallet-report@example.test");
        var stranger = login("OWNER", "wallet-report-other@example.test");
        long pet = pet(staff, owner, "Report Pet");
        long service = id(call(post(API + "/services"), staff, null, """
                {"name":"Walk","description":"Test","price":250,"currency":"RUB",
                 "active":true,"bookingRequired":false}
                """).andExpect(status().isCreated()));
        String wallet = API + "/owners/" + owner + "/wallet";
        long credit = id(call(post(wallet + "/top-ups"), staff, "report-credit", """
                {"amount":500}
                """).andExpect(status().isOk()));
        String request = payment(service, pet, null);
        long payment = id(call(post(wallet + "/payments"), buyer, "report-payment", request).andExpect(status().isOk()));
        assertThat(id(call(post(wallet + "/payments"), buyer, "report-payment", request)
                .andExpect(status().isOk()))).isEqualTo(payment);

        String orders = API + "/owners/" + owner + "/service-orders";
        long order = response(perform(get(orders), buyer).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].paymentId").value(payment))
                .andExpect(jsonPath("$.content[0].status").value("PAID"))).path("content").get(0).path("id").asLong();
        String orderUrl = orders + "/" + order;
        perform(get(orderUrl), stranger).andExpect(status().isForbidden());
        perform(post(orderUrl + "/accept"), buyer).andExpect(status().isForbidden());
        perform(post(orderUrl + "/accept"), staff).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));
        perform(post(orderUrl + "/accept"), staff).andExpect(status().isConflict());
        call(post(orderUrl + "/cancel"), staff, null, "{\"reason\":\" \"}").andExpect(status().isBadRequest());
        call(post(orderUrl + "/cancel"), staff, null, """
                {"reason":"Change of plans"}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        perform(post(orderUrl + "/accept"), staff).andExpect(status().isConflict());
        perform(get(wallet), buyer).andExpect(jsonPath("$.balance").value(250));
        long refund = id(call(post(wallet + "/payments/" + payment + "/refunds"), staff, "report-refund", """
                {"amount":75}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.balanceAfter").value(325)));

        // Fix timestamps so that cancel and refund tie and the period boundaries are exact.
        jdbc.update("UPDATE wallet_transactions SET created_at = TIMESTAMPTZ '2026-11-01 09:00:00+00' WHERE id = ?", credit);
        jdbc.update("UPDATE wallet_transactions SET created_at = TIMESTAMPTZ '2026-11-01 10:00:00+00' WHERE id = ?", payment);
        jdbc.update("UPDATE wallet_transactions SET created_at = TIMESTAMPTZ '2026-11-01 12:00:00+00' WHERE id = ?", refund);
        jdbc.update("""
                UPDATE service_order_events SET created_at = CASE new_status
                    WHEN 'PAID' THEN TIMESTAMPTZ '2026-11-01 10:00:00+00'
                    WHEN 'ACCEPTED' THEN TIMESTAMPTZ '2026-11-01 11:00:00+00'
                    ELSE TIMESTAMPTZ '2026-11-01 12:00:00+00' END
                WHERE order_id = ?
                """, order);

        String path = API + "/reports/owners/" + owner + "/wallet-timeline";
        String from = "2026-11-01T12:00:00+03:00";
        String to = "2026-11-01T13:00:00Z";
        var report = response(perform(timeline(path, from, to).accept(MediaType.APPLICATION_JSON), buyer)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.openingBalance").value(0))
                .andExpect(jsonPath("$.summary.topUps").value(500))
                .andExpect(jsonPath("$.summary.paid").value(250))
                .andExpect(jsonPath("$.summary.refunded").value(75))
                .andExpect(jsonPath("$.summary.netSpent").value(175))
                .andExpect(jsonPath("$.summary.closingBalance").value(325))
                .andExpect(jsonPath("$.services.length()").value(1))
                .andExpect(jsonPath("$.services[0].statusAtEnd").value("CANCELLED"))
                .andExpect(jsonPath("$.services[0].periodRefunded").value(75))
                .andExpect(jsonPath("$.services[0].refundedToEnd").value(75))
                .andExpect(jsonPath("$.events.length()").value(5))
                .andExpect(jsonPath("$.events[2].type").value("ACCEPTED"))
                .andExpect(jsonPath("$.events[2].balanceAfter").value(250))
                .andExpect(jsonPath("$.events[3].type").value("CANCELLED"))
                .andExpect(jsonPath("$.events[3].balanceAfter").value(250))
                .andExpect(jsonPath("$.events[3].balanceChange").value(0))
                .andExpect(jsonPath("$.events[3].reason").value("Change of plans"))
                .andExpect(jsonPath("$.events[4].type").value("REFUND"))
                .andExpect(jsonPath("$.events[4].paymentId").value(payment)));

        var xlsx = perform(timeline(path, from, to), staff).andExpect(status().isOk())
                .andExpect(content().contentType(ru.otus.ai.danilchenko.report.ReportController.XLSX))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"owner-wallet-" + owner
                        + "-2026-11-01T090000Z-2026-11-01T130000Z.xlsx\""))
                .andReturn().getResponse().getContentAsByteArray();
        try (var book = new org.apache.poi.xssf.usermodel.XSSFWorkbook(new java.io.ByteArrayInputStream(xlsx))) {
            assertThat(book.getNumberOfSheets()).isEqualTo(3);
            assertThat(book.getSheet("Сводка").getRow(13).getCell(1).getNumericCellValue()).isEqualTo(325);
            assertThat(book.getSheet("Услуги").getRow(3).getCell(9).getNumericCellValue()).isEqualTo(75);
            var events = book.getSheet("Хронология");
            var labels = java.util.Map.of("TOP_UP", "Пополнение", "PAYMENT", "Оплата услуги",
                    "ACCEPTED", "Принятие услуги в работу", "CANCELLED", "Отмена услуги", "REFUND", "Возврат");
            for (int i = 0; i < 5; i++) {
                var row = events.getRow(3 + i);
                var event = report.path("events").get(i);
                assertThat(row.getCell(1).getStringCellValue()).isEqualTo(labels.get(event.path("type").asText()));
                assertThat(row.getCell(13).getNumericCellValue()).isEqualTo(event.path("balanceAfter").asDouble());
            }
        }

        perform(timeline(path, "2026-11-01T10:30:00Z", to).param("format", "json"), buyer).andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.openingBalance").value(250))
                .andExpect(jsonPath("$.summary.paid").value(0))
                .andExpect(jsonPath("$.summary.refunded").value(75))
                .andExpect(jsonPath("$.summary.closingBalance").value(325))
                .andExpect(jsonPath("$.events[2].paymentId").value(payment));
        perform(timeline(path, from, "2026-11-01T12:00:00Z").param("format", "json"), buyer)
                .andExpect(status().isOk()).andExpect(jsonPath("$.events.length()").value(3))
                .andExpect(jsonPath("$.services[0].statusAtEnd").value("ACCEPTED"))
                .andExpect(jsonPath("$.services[0].refundedToEnd").value(0))
                .andExpect(jsonPath("$.summary.closingBalance").value(250));
        perform(timeline(path, to, "2026-11-01T14:00:00Z").param("format", "json"), buyer)
                .andExpect(status().isOk()).andExpect(jsonPath("$.events.length()").value(0))
                .andExpect(jsonPath("$.services.length()").value(0))
                .andExpect(jsonPath("$.summary.openingBalance").value(325))
                .andExpect(jsonPath("$.summary.closingBalance").value(325));
        perform(timeline(path, from, from), buyer).andExpect(status().isBadRequest());
        perform(timeline(path, from, to), stranger).andExpect(status().isForbidden());
        perform(timeline(path, from, to), null).andExpect(status().isUnauthorized());
        perform(timeline(API + "/reports/owners/999999/wallet-timeline", from, to), staff)
                .andExpect(status().isNotFound());
    }

    @Test
    void reportsLegacyPurchaseWithoutInventingServiceHistory() throws Exception {
        var staff = login("STAFF", "test-staff");
        long owner = owner(staff, "legacy-wallet-report");
        var buyer = login("OWNER", "legacy-wallet-report@example.test");
        long pet = pet(staff, owner, "Legacy Report Pet");
        long service = service(staff, "Legacy service", false);
        String wallet = API + "/owners/" + owner + "/wallet";
        long credit = id(call(post(wallet + "/top-ups"), staff, "legacy-credit", "{\"amount\":100}")
                .andExpect(status().isOk()));
        long paid = jdbc.queryForObject("""
                INSERT INTO wallet_transactions(owner_id, kind, amount, currency, balance_after, actor_role, actor_id,
                    service_id, service_name, pet_id, idempotency_key, request_signature, created_at)
                VALUES (?, 'PAYMENT', 100, 'RUB', 0, 'OWNER', ?, ?, 'Legacy service', ?, 'legacy-paid', 'legacy-paid',
                    TIMESTAMPTZ '2026-11-01 10:00:00+00') RETURNING id
                """, Long.class, owner, Long.toString(owner), service, pet);
        jdbc.update("UPDATE wallets SET balance = 0 WHERE owner_id = ?", owner);
        jdbc.update("UPDATE wallet_transactions SET created_at = TIMESTAMPTZ '2026-11-01 09:00:00+00' WHERE id = ?", credit);
        long refund = id(call(post(wallet + "/payments/" + paid + "/refunds"), staff, "legacy-return", "{\"amount\":25}")
                .andExpect(status().isOk()));
        jdbc.update("UPDATE wallet_transactions SET created_at = TIMESTAMPTZ '2026-11-01 12:00:00+00' WHERE id = ?", refund);
        perform(timeline(API + "/reports/owners/" + owner + "/wallet-timeline",
                "2026-11-01T11:00:00Z", "2026-11-01T13:00:00Z").param("format", "json"), buyer)
                .andExpect(status().isOk()).andExpect(jsonPath("$.events.length()").value(1))
                .andExpect(jsonPath("$.events[0].type").value("REFUND"))
                .andExpect(jsonPath("$.services[0].paymentId").value(paid))
                .andExpect(jsonPath("$.services[0].statusAtEnd").value("UNKNOWN"))
                .andExpect(jsonPath("$.summary.closingBalance").value(25));
    }

    private MockHttpServletRequestBuilder timeline(String path, String from, String to) {
        return get(path).param("from", from).param("to", to);
    }

    private int[] race(java.util.concurrent.Callable<ResultActions> first,
                       java.util.concurrent.Callable<ResultActions> second) throws Exception {
        var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var a = executor.submit(() -> {
                start.await();
                return first.call().andReturn().getResponse().getStatus();
            });
            var b = executor.submit(() -> {
                start.await();
                return second.call().andReturn().getResponse().getStatus();
            });
            start.countDown();
            return new int[]{a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS)};
        }
    }

    private String login(String role, String login) throws Exception {
        return response(call(post(API + "/auth/token"), null, null, """
                {"role":"%s","login":"%s","password":"%s"}
                """.formatted(role, login, PASSWORD)).andExpect(status().isOk())).path("token").asText();
    }

    private long owner(String staff, String name) throws Exception {
        return id(call(post(API + "/owners"), staff, null, """
                {"name":"%s","phone":"+79990000000","email":"%s@example.test","password":"%s"}
                """.formatted(name, name, PASSWORD)).andExpect(status().isCreated()));
    }

    private long pet(String staff, long owner, String name) throws Exception {
        return id(call(post(API + "/pets"), staff, null, """
                {"ownerId":%d,"name":"%s","species":"DOG"}
                """.formatted(owner, name)).andExpect(status().isCreated()));
    }

    private long service(String staff, String name, boolean bookingRequired) throws Exception {
        return id(call(post(API + "/services"), staff, null, """
                {"name":"%s","description":"Test service","price":100,"currency":"RUB","active":true,"bookingRequired":%s}
                """.formatted(name, bookingRequired)).andExpect(status().isCreated()));
    }

    private String payment(long service, long pet, Long booking) {
        return """
                {"serviceId":%d,"petId":%d,"bookingId":%s}
                """.formatted(service, pet, booking);
    }

    private long id(ResultActions result) throws Exception {
        return response(result).path("id").asLong();
    }

    private JsonNode response(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsByteArray());
    }

    private ResultActions call(MockHttpServletRequestBuilder request, String token, String key, String body) throws Exception {
        if (key != null) {
            request.header("Idempotency-Key", key);
        }
        return perform(request.contentType(MediaType.APPLICATION_JSON).content(body), token);
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, String token) throws Exception {
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return mvc.perform(request);
    }
}
