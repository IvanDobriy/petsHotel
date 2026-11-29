package ru.otus.ai.danilchenko.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.otus.ai.danilchenko.common.exception.ValidationException;
import ru.otus.ai.danilchenko.report.dto.OccupancyReportResponse;
import ru.otus.ai.danilchenko.report.excel.*;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(ReportController.class)
@Import({OccupancyExcelWriter.class, RevenueExcelWriter.class, PetHistoryExcelWriter.class,
        StatusSummaryExcelWriter.class, RoomUtilizationExcelWriter.class, BookingTimelineExcelWriter.class,
        OwnerWalletExcelWriter.class})
class ReportControllerTest {
    private static final String OCCUPANCY = "/api/v1/reports/occupancy";
    private static final String URL = OCCUPANCY + "?from=2026-01-01&to=2026-02-01";
    private static final LocalDate FROM = LocalDate.of(2026, 1, 1);
    private static final LocalDate TO = FROM.plusMonths(1);

    @Autowired MockMvc mvc;
    @MockBean ReportService service;
    @MockBean BookingTimelineService timelineService;
    @MockBean OwnerWalletReportService ownerWalletService;

    @BeforeEach
    void setUp() {
        when(service.occupancy(new ReportPeriod(FROM, TO)))
                .thenReturn(new OccupancyReportResponse(FROM, TO, 0, 0, 0, new BigDecimal("0.00")));
    }

    @Test
    void defaultsToXlsxWithDownloadName() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isOk())
                .andExpect(content().contentType(ReportController.XLSX))
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"occupancy-2026-01-01-2026-02-01.xlsx\""));
    }

    @Test
    void selectsJsonFromQueryOrAcceptHeader() throws Exception {
        mvc.perform(get(URL + "&format=json")).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
        mvc.perform(get(URL).accept(MediaType.APPLICATION_JSON)).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
        mvc.perform(get(URL).accept("application/json, */*")).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
        mvc.perform(get(URL + "&format=xlsx").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotAcceptable());
    }

    @Test
    void rejectsInvalidFormatAndPeriod() throws Exception {
        mvc.perform(get(URL + "&format=csv")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.format").exists());
        when(service.occupancy(new ReportPeriod(FROM, FROM)))
                .thenThrow(new ValidationException("to", "must be after 'from'"));
        mvc.perform(get(OCCUPANCY + "?from=2026-01-01&to=2026-01-01"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.to").exists());
    }
}
