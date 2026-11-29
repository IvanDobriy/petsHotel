package ru.otus.ai.danilchenko.booking;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import ru.otus.ai.danilchenko.auth.Actor;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class PetHotelApiTest {
    private static final String API = "/api/v1";
    private static final String REPORTS = API + "/reports";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void managesBookingAndExportsReports() throws Exception {
        long owner = createId("/owners", """
                {"name":"Test Owner","phone":"+70000000200","email":"integration@example.test","password":"integration-pass"}
                """);
        long pet = createId("/pets", """
                {"ownerId":%d,"name":"Test Pet","species":"CAT"}
                """.formatted(owner));
        long room = createId("/rooms", """
                {"code":"T-01","type":"COMFORT","capacity":2,"dailyPrice":100.50}
                """);
        var from = LocalDate.now().plusDays(10);
        var to = from.plusDays(3);
        String request = bookingBody(pet, room, from, to);
        var created = postJson("/bookings", request)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.totalPrice").value(301.50)).andReturn().getResponse();
        var location = created.getHeader("Location");
        postJson("/bookings", request).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Room is already booked for these dates"));
        perform(post(location + "/check-in")).andExpect(status().isConflict());
        perform(delete(API + "/pets/" + pet)).andExpect(status().isConflict());

        perform(post(location + "/confirm")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        perform(post(location + "/check-in")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHECKED_IN"));
        perform(post(location + "/check-out")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHECKED_OUT"));
        perform(delete(API + "/pets/" + pet)).andExpect(status().isConflict());

        String period = "?from=" + from.plusDays(1) + "&to=" + to;
        String occupancy = REPORTS + "/occupancy" + period;
        var data = json.readTree(perform(get(occupancy).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk()).andExpect(jsonPath("$.bookedRoomNights").value(2))
                .andReturn().getResponse().getContentAsByteArray());
        var file = perform(get(occupancy)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            var row = workbook.getSheet("Occupancy").getRow(3);
            assertThat(row.getCell(4).getNumericCellValue()).isEqualTo(data.get("bookedRoomNights").asDouble());
            assertThat(row.getCell(5).getNumericCellValue()).isEqualTo(data.get("occupancyPercent").asDouble());
        }

        perform(get(REPORTS + "/revenue" + period + "&format=json")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue").value(301.50));
        perform(get(REPORTS + "/bookings/status-summary" + period + "&format=json"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.countsByStatus.CHECKED_OUT").value(1));
        perform(get(REPORTS + "/pets/" + pet + "/history" + period + "&format=json"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalSpent").value(301.50));
        perform(get(REPORTS + "/rooms/utilization" + period + "&format=json&size=1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].bookedNights").value(0))
                .andExpect(jsonPath("$.totalPages").value(5));
        perform(get(REPORTS + "/rooms/utilization" + period + "&format=json&page=4&size=1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].bookedNights").value(2));
        perform(get(REPORTS + "/pets/9999/history" + period + "&format=json"))
                .andExpect(status().isNotFound());
        perform(get(REPORTS + "/occupancy?from=" + to + "&to=" + to.plusDays(1) + "&format=json"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.bookedRoomNights").value(0));
    }

    @Test
    void serializesConcurrentBookingsForTheSameRoom() throws Exception {
        long room = createId("/rooms", """
                {"code":"RACE-1","type":"LUX","capacity":3,"dailyPrice":200.00}
                """);
        var from = LocalDate.now().plusDays(30);
        var to = from.plusDays(2);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = executor.submit(() -> bookAfter(start, 1, room, from, to));
            var second = executor.submit(() -> bookAfter(start, 2, room, from, to));
            start.countDown();
            assertThat(new int[]{first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)})
                    .containsExactlyInAnyOrder(201, 409);
        }

        postJson("/bookings", bookingBody(2, room, to, to.plusDays(1))).andExpect(status().isCreated());
        perform(get(API + "/rooms/active").param("type", "LUX")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
        perform(delete(API + "/rooms/" + room)).andExpect(status().isNoContent());
        perform(get(API + "/rooms/active").param("type", "LUX")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        postJson("/bookings", bookingBody(1, room, to.plusDays(1), to.plusDays(2)))
                .andExpect(status().isNotFound());
    }

    @Test
    void exposesOpenApiForHotelAndReportEndpoints() throws Exception {
        perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths.*.*.tags[*]", hasItems("Pets", "Rooms", "Bookings", "Reports")))
                .andExpect(jsonPath("$['paths']['/api/v1/reports/occupancy']['get']['responses']['200']['content']"
                        + "['application/vnd.openxmlformats-officedocument.spreadsheetml.sheet']['schema']['format']")
                        .value("binary"));
    }

    @Test
    void noLongerExposesTheTemplateUsersApi() throws Exception {
        perform(get("/api/v1/users")).andExpect(status().isNotFound());
        perform(get("/v3/api-docs")).andExpect(jsonPath("$['paths']['/api/v1/users']").doesNotExist());
    }

    private int bookAfter(CountDownLatch start, long pet, long room, LocalDate from, LocalDate to) throws Exception {
        start.await();
        return postJson("/bookings", bookingBody(pet, room, from, to)).andReturn().getResponse().getStatus();
    }

    private String bookingBody(long pet, long room, LocalDate from, LocalDate to) {
        return """
                {"petId":%d,"roomId":%d,"checkIn":"%s","checkOut":"%s"}
                """.formatted(pet, room, from, to);
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        var staff = UsernamePasswordAuthenticationToken.authenticated(
                new Actor(Actor.Role.STAFF, "test-staff", null), null,
                java.util.List.of(new SimpleGrantedAuthority("ROLE_STAFF")));
        return mvc.perform(request.with(authentication(staff)));
    }

    private ResultActions postJson(String path, String body) throws Exception {
        return perform(post(API + path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long createId(String path, String body) throws Exception {
        return json.readTree(postJson(path, body).andExpect(status().isCreated()).andReturn()
                .getResponse().getContentAsByteArray()).get("id").asLong();
    }
}
