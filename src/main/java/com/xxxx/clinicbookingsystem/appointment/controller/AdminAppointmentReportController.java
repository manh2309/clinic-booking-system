package com.xxxx.clinicbookingsystem.appointment.controller;

import com.xxxx.clinicbookingsystem.appointment.repository.AppointmentRepository;
import com.xxxx.clinicbookingsystem.common.enums.AppointmentStatus;
import com.xxxx.clinicbookingsystem.common.response.ApiResponse;
import com.xxxx.clinicbookingsystem.payment.AppointmentPaymentRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import com.xxxx.clinicbookingsystem.common.exception.AppException;
import com.xxxx.clinicbookingsystem.common.exception.ErrorCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/reports/appointments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAppointmentReportController {
    private final AppointmentRepository appointments;

    private final AppointmentPaymentRepository payments;

    public record RevenueRow(LocalDate day, long count, long amountVnd) {}

    @GetMapping("/revenue")
    public ApiResponse<List<RevenueRow>> revenue(
            @RequestParam LocalDate from,
            @RequestParam LocalDate to,
            @RequestParam(required = false) Long doctorId) {
        validateRange(from, to);
        return ApiResponse.success(revenueRows(from, to, doctorId));
    }

    private List<RevenueRow> revenueRows(LocalDate from, LocalDate to, Long doctorId) {
        return payments.dailyRevenue(from.atStartOfDay(), to.plusDays(1).atStartOfDay(), doctorId).stream()
                .map(row -> new RevenueRow(row.getDay(), row.getCount(), row.getAmount()))
                .toList();
    }

    public record DailyCount(LocalDate day, AppointmentStatus status, long total) {}

    @GetMapping
    public ApiResponse<List<DailyCount>> daily(
            @RequestParam LocalDate from,
            @RequestParam LocalDate to,
            @RequestParam(required = false) Long doctorId) {
        return ApiResponse.success(counts(from, to, doctorId));
    }

    @GetMapping("/xlsx")
    public ResponseEntity<byte[]> export(
            @RequestParam LocalDate from,
            @RequestParam LocalDate to,
            @RequestParam(required = false) Long doctorId) throws IOException {
        var counts = counts(from, to, doctorId);
        try (var workbook = new XSSFWorkbook(); var buffer = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Lịch hẹn theo ngày");
            var period = sheet.createRow(0);
            period.createCell(0).setCellValue("Từ ngày");
            period.createCell(1).setCellValue(from.toString());
            period.createCell(2).setCellValue("Đến ngày");
            period.createCell(3).setCellValue(to.toString());
            if (doctorId != null) {
                period.createCell(4).setCellValue("Mã bác sĩ");
                period.createCell(5).setCellValue(doctorId);
            }

            var header = sheet.createRow(2);
            header.createCell(0).setCellValue("Ngày khám");
            header.createCell(1).setCellValue("Trạng thái");
            header.createCell(2).setCellValue("Số lịch");
            int rowNumber = 3;
            for (var count : counts) {
                var row = sheet.createRow(rowNumber++);
                row.createCell(0).setCellValue(count.day().toString());
                row.createCell(1).setCellValue(count.status().name());
                row.createCell(2).setCellValue(count.total());
            }
            sheet.setColumnWidth(0, 4600);
            sheet.setColumnWidth(1, 5400);
            sheet.setColumnWidth(2, 3800);
            sheet.createFreezePane(0, 3);
            var revenue = workbook.createSheet("Doanh thu thử nghiệm");
            var labels = revenue.createRow(0);
            labels.createCell(0).setCellValue("Ngày thanh toán");
            labels.createCell(1).setCellValue("Giao dịch thành công");
            labels.createCell(2).setCellValue("Số tiền thử nghiệm (VND)");
            int revenueRow = 1;
            for (var item : revenueRows(from, to, doctorId)) {
                var row = revenue.createRow(revenueRow++);
                row.createCell(0).setCellValue(item.day().toString());
                row.createCell(1).setCellValue(item.count());
                row.createCell(2).setCellValue(item.amountVnd());
            }
            for (int col = 0; col < 3; col++) revenue.setColumnWidth(col, 6400);
            revenue.createFreezePane(0, 1);
            workbook.write(buffer);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=lich-hen-" + from + "_" + to + ".xlsx")
                    .body(buffer.toByteArray());
        }
    }

    private List<DailyCount> counts(LocalDate from, LocalDate to, Long doctorId) {
        validateRange(from, to);
        return appointments.countByDayAndStatus(from.atStartOfDay(), to.plusDays(1).atStartOfDay(), doctorId).stream()
                .map(row -> new DailyCount(row.getDay(), row.getStatus(), row.getTotal()))
                .toList();
    }

    private void validateRange(LocalDate from, LocalDate to) {
        if (from.isAfter(to) || ChronoUnit.DAYS.between(from, to) >= 366 || to.equals(LocalDate.MAX)) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }
    }
}
