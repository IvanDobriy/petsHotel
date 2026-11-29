package ru.otus.ai.danilchenko.report;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.bind.annotation.*;
import ru.otus.ai.danilchenko.common.exception.ValidationException;
import ru.otus.ai.danilchenko.report.dto.BookingTimelineReport;
import ru.otus.ai.danilchenko.report.dto.OwnerWalletReport;
import ru.otus.ai.danilchenko.report.excel.*;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class ReportController {
    public static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final String REPORT_DESCRIPTION =
            "Period [from, to). XLSX by default. Use format=json or Accept: application/json for JSON.";
    private static final MediaType XLSX_TYPE = MediaType.parseMediaType(XLSX);
    private static final List<MediaType> FORMATS = List.of(XLSX_TYPE, MediaType.APPLICATION_JSON);

    private final ReportService service;
    private final OwnerWalletReportService ownerWalletService;
    private final OwnerWalletExcelWriter ownerWalletWriter;
    private final BookingTimelineService timelineService;
    private final BookingTimelineExcelWriter timelineWriter;
    private final OccupancyExcelWriter occupancy;
    private final RevenueExcelWriter revenue;
    private final PetHistoryExcelWriter petHistory;
    private final StatusSummaryExcelWriter statusSummary;
    private final RoomUtilizationExcelWriter roomUtilization;

    @GetMapping(value = "/occupancy", produces = {XLSX, MediaType.APPLICATION_JSON_VALUE})
    @Operation(summary = "Occupancy", description = REPORT_DESCRIPTION)
    @ApiResponse(responseCode = "200", description = "Report", content = {
            @Content(mediaType = XLSX, schema = @Schema(type = "string", format = "binary")),
            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
    })
    @ApiResponse(responseCode = "400", description = "Invalid report parameters")
    @ApiResponse(responseCode = "406", description = "Requested representation is unavailable")
    public ResponseEntity<?> occupancy(
            @Parameter(required = true)
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(required = true)
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(schema = @Schema(allowableValues = {"xlsx", "json"}, defaultValue = "xlsx"))
            @RequestParam(required = false) String format,
            @Parameter(hidden = true) @RequestHeader HttpHeaders headers) throws HttpMediaTypeNotAcceptableException {
        var period = new ReportPeriod(from, to);
        var mediaType = selectFormat(format, headers);
        return respond(mediaType, "occupancy", period, service.occupancy(period), occupancy);
    }

    @GetMapping(value = "/revenue", produces = {XLSX, MediaType.APPLICATION_JSON_VALUE})
    @Operation(summary = "Revenue by room type", description = REPORT_DESCRIPTION)
    @ApiResponse(responseCode = "200", description = "Report", content = {
            @Content(mediaType = XLSX, schema = @Schema(type = "string", format = "binary")),
            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
    })
    @ApiResponse(responseCode = "400", description = "Invalid report parameters")
    @ApiResponse(responseCode = "406", description = "Requested representation is unavailable")
    public ResponseEntity<?> revenue(
            @Parameter(required = true)
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(required = true)
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(schema = @Schema(allowableValues = {"xlsx", "json"}, defaultValue = "xlsx"))
            @RequestParam(required = false) String format,
            @Parameter(hidden = true) @RequestHeader HttpHeaders headers) throws HttpMediaTypeNotAcceptableException {
        var period = new ReportPeriod(from, to);
        var mediaType = selectFormat(format, headers);
        return respond(mediaType, "revenue", period, service.revenue(period), revenue);
    }

    @GetMapping(value = "/pets/{petId}/history", produces = {XLSX, MediaType.APPLICATION_JSON_VALUE})
    @Operation(summary = "Pet booking history", description = REPORT_DESCRIPTION)
    @ApiResponse(responseCode = "200", description = "Report", content = {
            @Content(mediaType = XLSX, schema = @Schema(type = "string", format = "binary")),
            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
    })
    @ApiResponse(responseCode = "400", description = "Invalid report parameters")
    @ApiResponse(responseCode = "404", description = "Pet not found")
    @ApiResponse(responseCode = "406", description = "Requested representation is unavailable")
    public ResponseEntity<?> petHistory(
            @PathVariable long petId,
            @Parameter(required = true)
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(required = true)
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(schema = @Schema(allowableValues = {"xlsx", "json"}, defaultValue = "xlsx"))
            @RequestParam(required = false) String format,
            @Parameter(hidden = true) @RequestHeader HttpHeaders headers) throws HttpMediaTypeNotAcceptableException {
        var period = new ReportPeriod(from, to);
        var mediaType = selectFormat(format, headers);
        return respond(mediaType, "pet-history", period, service.petHistory(petId, period), petHistory);
    }

    @GetMapping(value = "/bookings/status-summary", produces = {XLSX, MediaType.APPLICATION_JSON_VALUE})
    @Operation(summary = "Booking status summary", description = REPORT_DESCRIPTION)
    @ApiResponse(responseCode = "200", description = "Report", content = {
            @Content(mediaType = XLSX, schema = @Schema(type = "string", format = "binary")),
            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
    })
    @ApiResponse(responseCode = "400", description = "Invalid report parameters")
    @ApiResponse(responseCode = "406", description = "Requested representation is unavailable")
    public ResponseEntity<?> statusSummary(
            @Parameter(required = true)
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(required = true)
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(schema = @Schema(allowableValues = {"xlsx", "json"}, defaultValue = "xlsx"))
            @RequestParam(required = false) String format,
            @Parameter(hidden = true) @RequestHeader HttpHeaders headers) throws HttpMediaTypeNotAcceptableException {
        var period = new ReportPeriod(from, to);
        var mediaType = selectFormat(format, headers);
        return respond(mediaType, "booking-status-summary", period, service.statusSummary(period), statusSummary);
    }

    @GetMapping(value = "/rooms/utilization", produces = {XLSX, MediaType.APPLICATION_JSON_VALUE})
    @Operation(summary = "Room utilization", description = REPORT_DESCRIPTION)
    @ApiResponse(responseCode = "200", description = "Report", content = {
            @Content(mediaType = XLSX, schema = @Schema(type = "string", format = "binary")),
            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
    })
    @ApiResponse(responseCode = "400", description = "Invalid report parameters")
    @ApiResponse(responseCode = "406", description = "Requested representation is unavailable")
    public ResponseEntity<?> utilization(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @Parameter(required = true)
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(required = true)
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(schema = @Schema(allowableValues = {"xlsx", "json"}, defaultValue = "xlsx"))
            @RequestParam(required = false) String format,
            @Parameter(hidden = true) @RequestHeader HttpHeaders headers) throws HttpMediaTypeNotAcceptableException {
        var period = new ReportPeriod(from, to);
        var mediaType = selectFormat(format, headers);
        return respond(mediaType, "room-utilization", period, service.utilization(period, page, size), roomUtilization);
    }

    @GetMapping(value = "/bookings/{bookingId}/timeline", produces = {XLSX, MediaType.APPLICATION_JSON_VALUE})
    @Operation(summary = "Booking status and payment timeline",
            description = "Event timestamps with UTC offsets, including from and excluding to. "
                    + "Staff or the booking pet's owner. " + REPORT_DESCRIPTION)
    @ApiResponse(responseCode = "200", description = "Booking timeline", content = {
            @Content(mediaType = XLSX, schema = @Schema(type = "string", format = "binary")),
            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = BookingTimelineReport.class))
    })
    @ApiResponse(responseCode = "400", description = "Invalid report parameters")
    @ApiResponse(responseCode = "401", description = "Authentication required")
    @ApiResponse(responseCode = "403", description = "Booking belongs to another owner")
    @ApiResponse(responseCode = "404", description = "Booking not found")
    @ApiResponse(responseCode = "406", description = "Requested representation is unavailable")
    public ResponseEntity<?> timeline(
            @PathVariable long bookingId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @Parameter(schema = @Schema(allowableValues = {"xlsx", "json"}, defaultValue = "xlsx"))
            @RequestParam(required = false) String format,
            @Parameter(hidden = true) @RequestHeader HttpHeaders headers) throws HttpMediaTypeNotAcceptableException {
        var mediaType = selectFormat(format, headers);
        var report = timelineService.timeline(bookingId, from.toInstant(), to.toInstant());
        var name = "booking-timeline-%d-%s-%s".formatted(bookingId,
                report.from().toString().replace(":", ""), report.to().toString().replace(":", ""));
        return respond(mediaType, name, report, timelineWriter);
    }

    @GetMapping(value = "/owners/{ownerId}/wallet-timeline", produces = {XLSX, MediaType.APPLICATION_JSON_VALUE})
    @Operation(summary = "Owner service and wallet history",
            description = "Wallet balances, purchases and service transitions in [from, to). "
                    + "Staff or the wallet owner. " + REPORT_DESCRIPTION)
    @ApiResponse(responseCode = "200", description = "Owner wallet history", content = {
            @Content(mediaType = XLSX, schema = @Schema(type = "string", format = "binary")),
            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = OwnerWalletReport.class))
    })
    @ApiResponse(responseCode = "400", description = "Invalid report parameters")
    @ApiResponse(responseCode = "401", description = "Authentication required")
    @ApiResponse(responseCode = "403", description = "Access to another owner's wallet is forbidden")
    @ApiResponse(responseCode = "404", description = "Owner wallet not found")
    public ResponseEntity<?> ownerWalletTimeline(
            @PathVariable long ownerId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @Parameter(schema = @Schema(allowableValues = {"xlsx", "json"}, defaultValue = "xlsx"))
            @RequestParam(required = false) String format,
            @Parameter(hidden = true) @RequestHeader HttpHeaders headers) throws HttpMediaTypeNotAcceptableException {
        var mediaType = selectFormat(format, headers);
        var report = ownerWalletService.timeline(ownerId, from.toInstant(), to.toInstant());
        var name = "owner-wallet-%d-%s-%s".formatted(ownerId,
                report.summary().from().toString().replace(":", ""), report.summary().to().toString().replace(":", ""));
        return respond(mediaType, name, report, ownerWalletWriter);
    }

    private MediaType selectFormat(String format, HttpHeaders headers) throws HttpMediaTypeNotAcceptableException {
        List<MediaType> accepted;
        try {
            accepted = headers.getAccept();
        } catch (InvalidMediaTypeException ex) {
            throw new HttpMediaTypeNotAcceptableException(FORMATS);
        }

        if (format != null) {
            MediaType requested = switch (format) {
                case "xlsx" -> XLSX_TYPE;
                case "json" -> MediaType.APPLICATION_JSON;
                default -> throw new ValidationException("format", "must be 'json' or 'xlsx'");
            };
            if (preference(requested, accepted).quality() == 0) {
                throw new HttpMediaTypeNotAcceptableException(FORMATS);
            }
            return requested;
        }

        var xlsx = preference(XLSX_TYPE, accepted);
        var json = preference(MediaType.APPLICATION_JSON, accepted);
        if (xlsx.quality() == 0 && json.quality() == 0) {
            throw new HttpMediaTypeNotAcceptableException(FORMATS);
        }
        boolean prefersJson = json.quality() > xlsx.quality()
                || json.quality() == xlsx.quality() && json.specificity() > xlsx.specificity();
        return prefersJson ? MediaType.APPLICATION_JSON : XLSX_TYPE;
    }

    private Preference preference(MediaType type, List<MediaType> accepted) {
        if (accepted.isEmpty()) {
            return new Preference(1, 0);
        }
        int bestSpecificity = -1;
        double quality = 0;
        for (MediaType range : accepted) {
            if (!range.includes(type)) {
                continue;
            }
            int specificity = range.isWildcardType() ? 0 : range.isWildcardSubtype() ? 1 : 2;
            if (specificity > bestSpecificity
                    || specificity == bestSpecificity && range.getQualityValue() > quality) {
                bestSpecificity = specificity;
                quality = range.getQualityValue();
            }
        }
        return new Preference(quality, bestSpecificity);
    }

    private record Preference(double quality, int specificity) {
    }

    private <T> ResponseEntity<?> respond(MediaType type, String name, ReportPeriod period, T report,
                                          ExcelReportWriter<T> writer) {
        return respond(type, "%s-%s-%s".formatted(name, period.from(), period.to()), report, writer);
    }

    private <T> ResponseEntity<?> respond(MediaType type, String name, T report, ExcelReportWriter<T> writer) {
        if (MediaType.APPLICATION_JSON.equals(type)) {
            return ResponseEntity.ok().contentType(type).body(report);
        }
        String filename = name + ".xlsx";
        return ResponseEntity.ok().contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(writer.write(report));
    }
}
