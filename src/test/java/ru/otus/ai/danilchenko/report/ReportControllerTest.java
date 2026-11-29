package ru.otus.ai.danilchenko.report;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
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
import ru.otus.ai.danilchenko.report.dto.OwnerWalletReport;
import ru.otus.ai.danilchenko.report.excel.OwnerWalletExcelWriter;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(ReportController.class)
@Import(OwnerWalletExcelWriter.class)
class ReportControllerTest {
    private static final String PATH = "/api/v1/reports/owners/1/wallet-timeline";
    private static final String URL = PATH + "?from=2026-01-01T00:00:00Z&to=2026-02-01T00:00:00Z";
    private static final Instant FROM = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2026-02-01T00:00:00Z");

    @Autowired MockMvc mvc;
    @MockBean OwnerWalletReportService ownerWalletService;

    @BeforeEach
    void setUp() {
        var zero = new BigDecimal("0.00");
        var summary = new OwnerWalletReport.Summary(1, "Owner", FROM, TO, "RUB", zero, zero, zero, zero, zero, zero);
        when(ownerWalletService.timeline(1, FROM, TO)).thenReturn(new OwnerWalletReport(summary, List.of(), List.of()));
    }

    @Test
    void defaultsToXlsxWithDownloadName() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isOk())
                .andExpect(content().contentType(ReportController.XLSX))
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"owner-wallet-1-2026-01-01T000000Z-2026-02-01T000000Z.xlsx\""));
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
        when(ownerWalletService.timeline(1, FROM, FROM))
                .thenThrow(new ValidationException("to", "must be after 'from'"));
        mvc.perform(get(PATH + "?from=" + FROM + "&to=" + FROM))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.to").exists());
    }
}
