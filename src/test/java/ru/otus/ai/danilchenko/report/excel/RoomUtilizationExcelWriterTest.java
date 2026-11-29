package ru.otus.ai.danilchenko.report.excel;

import java.util.List;
import org.junit.jupiter.api.Test;
import ru.otus.ai.danilchenko.common.dto.PageResponse;
import ru.otus.ai.danilchenko.report.dto.RoomUtilizationResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.otus.ai.danilchenko.report.excel.ExcelWriterAssertions.*;

class RoomUtilizationExcelWriterTest {
    @Test
    void writesHeadersForEmptyPage() throws Exception {
        var page = new PageResponse<RoomUtilizationResponse>(List.of(), 0, 20, 0);
        try (var workbook = open(new RoomUtilizationExcelWriter().write(page))) {
            var sheet = workbook.getSheet("RoomUtilization");
            layout(sheet, "Room utilization", "Room ID", "Code", "Type", "Bookings count", "Booked nights", "Revenue", "Utilization %");
            assertThat(sheet.getPhysicalNumberOfRows()).isEqualTo(2);
        }
    }
}
