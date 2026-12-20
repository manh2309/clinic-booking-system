package com.xxxx.clinicbookingsystem.appointment.controller;

import com.xxxx.clinicbookingsystem.appointment.repository.AppointmentRepository;
import com.xxxx.clinicbookingsystem.common.enums.AppointmentStatus;
import com.xxxx.clinicbookingsystem.common.exception.AppException;
import com.xxxx.clinicbookingsystem.common.exception.ErrorCode;
import com.xxxx.clinicbookingsystem.common.response.ApiResponse;
import com.xxxx.clinicbookingsystem.doctor.repository.DoctorRepository;
import com.xxxx.clinicbookingsystem.payment.AppointmentPaymentRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.RegionUtil;
import org.apache.poi.xssf.usermodel.DefaultIndexedColorMap;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/reports/appointments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAppointmentReportController {
    private final AppointmentRepository appointments;
    private final AppointmentPaymentRepository payments;
    private final DoctorRepository doctors;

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
        var revList = revenueRows(from, to, doctorId);
        String doctorLabel = doctorId == null
                ? "Tất cả bác sĩ"
                : doctors.findById(doctorId)
                        .map(d -> "#" + d.getId() + " - " + sanitizeFormula(d.getFullName()))
                        .orElse("Mã bác sĩ #" + doctorId);

        try (var wb = new XSSFWorkbook(); var buffer = new ByteArrayOutputStream()) {
            short numFmt = wb.createDataFormat().getFormat("#,##0");
            short vndFmt = wb.createDataFormat().getFormat("#,##0 \"VND\"");

            var titleStyle = makeStyle(wb, new Color(30, 58, 95), Color.WHITE, 13, true, HorizontalAlignment.CENTER, (short) 0, false);
            var metaLabelStyle = makeStyle(wb, new Color(235, 242, 250), new Color(30, 58, 95), 11, true, HorizontalAlignment.LEFT, (short) 0, true);
            var metaValStyle = makeStyle(wb, new Color(248, 250, 252), new Color(15, 23, 42), 11, false, HorizontalAlignment.LEFT, (short) 0, true);
            var headerStyle = makeStyle(wb, new Color(30, 64, 175), Color.WHITE, 11, true, HorizontalAlignment.CENTER, (short) 0, true);

            var dateEven = makeStyle(wb, Color.WHITE, new Color(15, 23, 42), 11, false, HorizontalAlignment.CENTER, (short) 0, true);
            var dateOdd = makeStyle(wb, new Color(248, 250, 252), new Color(15, 23, 42), 11, false, HorizontalAlignment.CENTER, (short) 0, true);
            var numEven = makeStyle(wb, Color.WHITE, new Color(15, 23, 42), 11, true, HorizontalAlignment.RIGHT, numFmt, true);
            var numOdd = makeStyle(wb, new Color(248, 250, 252), new Color(15, 23, 42), 11, true, HorizontalAlignment.RIGHT, numFmt, true);
            var vndEven = makeStyle(wb, Color.WHITE, new Color(3, 105, 161), 11, true, HorizontalAlignment.RIGHT, vndFmt, true);
            var vndOdd = makeStyle(wb, new Color(248, 250, 252), new Color(3, 105, 161), 11, true, HorizontalAlignment.RIGHT, vndFmt, true);

            var totalLabelStyle = makeStyle(wb, new Color(219, 234, 254), new Color(30, 58, 95), 11, true, HorizontalAlignment.CENTER, (short) 0, true);
            var totalNumStyle = makeStyle(wb, new Color(219, 234, 254), new Color(30, 58, 95), 11, true, HorizontalAlignment.RIGHT, numFmt, true);
            var totalVndStyle = makeStyle(wb, new Color(220, 252, 231), new Color(20, 83, 45), 11, true, HorizontalAlignment.RIGHT, vndFmt, true);
            var totalRevLabelStyle = makeStyle(wb, new Color(220, 252, 231), new Color(20, 83, 45), 11, true, HorizontalAlignment.CENTER, (short) 0, true);

            Map<AppointmentStatus, XSSFCellStyle> badgeStyles = new EnumMap<>(AppointmentStatus.class);
            badgeStyles.put(AppointmentStatus.COMPLETED, makeStyle(wb, new Color(220, 252, 231), new Color(22, 101, 52), 11, true, HorizontalAlignment.CENTER, (short) 0, true));
            badgeStyles.put(AppointmentStatus.CONFIRMED, makeStyle(wb, new Color(224, 242, 254), new Color(7, 89, 133), 11, true, HorizontalAlignment.CENTER, (short) 0, true));
            badgeStyles.put(AppointmentStatus.PENDING, makeStyle(wb, new Color(254, 243, 199), new Color(146, 64, 14), 11, true, HorizontalAlignment.CENTER, (short) 0, true));
            badgeStyles.put(AppointmentStatus.CANCELED, makeStyle(wb, new Color(254, 226, 226), new Color(153, 27, 27), 11, true, HorizontalAlignment.CENTER, (short) 0, true));
            badgeStyles.put(AppointmentStatus.EXPIRED, makeStyle(wb, new Color(241, 245, 249), new Color(71, 85, 105), 11, true, HorizontalAlignment.CENTER, (short) 0, true));
            badgeStyles.put(AppointmentStatus.NO_SHOW, makeStyle(wb, new Color(255, 237, 213), new Color(154, 52, 18), 11, true, HorizontalAlignment.CENTER, (short) 0, true));

            // ==================== SHEET 1: LỊCH HẸN THEO NGÀY ====================
            var sheet = wb.createSheet("Lịch hẹn theo ngày");
            var s1Title = sheet.createRow(0);
            s1Title.setHeightInPoints(30);
            var s1TitleCell = s1Title.createCell(0);
            s1TitleCell.setCellValue("BÁO CÁO THỐNG KÊ LỊCH HẸN KHÁM BỆNH THEO THỜI GIAN");
            s1TitleCell.setCellStyle(titleStyle);
            mergeAndBorder(sheet, new CellRangeAddress(0, 0, 0, 3), BorderStyle.THIN);

            var s1Meta1 = sheet.createRow(1);
            s1Meta1.setHeightInPoints(22);
            setCell(s1Meta1, 0, "Từ ngày", metaLabelStyle);
            setCell(s1Meta1, 1, from.toString(), metaValStyle);
            setCell(s1Meta1, 2, "Đến ngày", metaLabelStyle);
            setCell(s1Meta1, 3, to.toString(), metaValStyle);

            var s1Meta2 = sheet.createRow(2);
            s1Meta2.setHeightInPoints(22);
            setCell(s1Meta2, 0, "Phạm vi bác sĩ", metaLabelStyle);
            setCell(s1Meta2, 1, doctorLabel, metaValStyle);
            setCell(s1Meta2, 2, "Mã bác sĩ", metaLabelStyle);
            var docIdCell = s1Meta2.createCell(3);
            docIdCell.setCellStyle(metaValStyle);
            if (doctorId != null) {
                docIdCell.setCellValue(doctorId);
            } else {
                docIdCell.setCellValue("Tất cả");
            }

            var s1Header = sheet.createRow(4);
            s1Header.setHeightInPoints(26);
            setCell(s1Header, 0, "Ngày khám", headerStyle);
            setCell(s1Header, 1, "Mã trạng thái", headerStyle);
            setCell(s1Header, 2, "Diễn giải trạng thái", headerStyle);
            setCell(s1Header, 3, "Số lượng lịch", headerStyle);

            int rIdx = 5;
            for (int i = 0; i < counts.size(); i++) {
                var count = counts.get(i);
                var row = sheet.createRow(rIdx++);
                row.setHeightInPoints(22);
                boolean even = (i % 2 == 0);
                var badge = badgeStyles.getOrDefault(count.status(), dateEven);
                setCell(row, 0, count.day().toString(), even ? dateEven : dateOdd);
                setCell(row, 1, count.status().name(), badge);
                setCell(row, 2, statusVi(count.status()), badge);
                var totalCell = row.createCell(3);
                totalCell.setCellValue(count.total());
                totalCell.setCellStyle(even ? numEven : numOdd);
            }

            var s1Total = sheet.createRow(rIdx);
            s1Total.setHeightInPoints(25);
            setCell(s1Total, 0, "TỔNG CỘNG LỊCH HẸN", totalLabelStyle);
            mergeAndBorder(sheet, new CellRangeAddress(rIdx, rIdx, 0, 2), BorderStyle.THIN);
            s1Total.getCell(0).setCellStyle(totalLabelStyle);
            var s1SumCell = s1Total.createCell(3);
            s1SumCell.setCellStyle(totalNumStyle);
            if (!counts.isEmpty()) {
                s1SumCell.setCellFormula("SUM(D6:D" + rIdx + ")");
            } else {
                s1SumCell.setCellValue(0);
            }

            sheet.setColumnWidth(0, 5200);
            sheet.setColumnWidth(1, 5600);
            sheet.setColumnWidth(2, 6800);
            sheet.setColumnWidth(3, 5200);
            sheet.setFitToPage(true);
            sheet.getPrintSetup().setFitWidth((short) 1);
            sheet.getPrintSetup().setFitHeight((short) 0);
            sheet.createFreezePane(0, 5);

            // ==================== SHEET 2: DOANH THU THỬ NGHIỆM ====================
            var revenue = wb.createSheet("Doanh thu thử nghiệm");
            var s2Title = revenue.createRow(0);
            s2Title.setHeightInPoints(30);
            var s2TitleCell = s2Title.createCell(0);
            s2TitleCell.setCellValue("BÁO CÁO THỐNG KÊ DOANH THU THANH TOÁN MÃ QR");
            s2TitleCell.setCellStyle(titleStyle);
            mergeAndBorder(revenue, new CellRangeAddress(0, 0, 0, 2), BorderStyle.THIN);

            var s2Meta = revenue.createRow(1);
            s2Meta.setHeightInPoints(22);
            setCell(s2Meta, 0, "Từ " + from + " đến " + to, metaLabelStyle);
            setCell(s2Meta, 1, "Bác sĩ: " + doctorLabel, metaValStyle);
            setCell(s2Meta, 2, "Nguồn đối soát: VNPAY-QR IPN", metaValStyle);

            var s2Header = revenue.createRow(3);
            s2Header.setHeightInPoints(26);
            setCell(s2Header, 0, "Ngày thanh toán", headerStyle);
            setCell(s2Header, 1, "Giao dịch thành công", headerStyle);
            setCell(s2Header, 2, "Số tiền thực thu (VND)", headerStyle);

            int revIdx = 4;
            for (int i = 0; i < revList.size(); i++) {
                var item = revList.get(i);
                var row = revenue.createRow(revIdx++);
                row.setHeightInPoints(22);
                boolean even = (i % 2 == 0);
                setCell(row, 0, item.day().toString(), even ? dateEven : dateOdd);
                var cntCell = row.createCell(1);
                cntCell.setCellValue(item.count());
                cntCell.setCellStyle(even ? numEven : numOdd);
                var amtCell = row.createCell(2);
                amtCell.setCellValue(item.amountVnd());
                amtCell.setCellStyle(even ? vndEven : vndOdd);
            }

            var s2Total = revenue.createRow(revIdx);
            s2Total.setHeightInPoints(25);
            setCell(s2Total, 0, "TỔNG CỘNG DOANH THU", totalRevLabelStyle);
            var s2CntSum = s2Total.createCell(1);
            s2CntSum.setCellStyle(totalRevLabelStyle);
            var s2AmtSum = s2Total.createCell(2);
            s2AmtSum.setCellStyle(totalVndStyle);
            if (!revList.isEmpty()) {
                s2CntSum.setCellFormula("SUM(B5:B" + revIdx + ")");
                s2AmtSum.setCellFormula("SUM(C5:C" + revIdx + ")");
            } else {
                s2CntSum.setCellValue(0);
                s2AmtSum.setCellValue(0);
            }

            revenue.setColumnWidth(0, 7400);
            revenue.setColumnWidth(1, 7000);
            revenue.setColumnWidth(2, 7800);
            revenue.setFitToPage(true);
            revenue.getPrintSetup().setFitWidth((short) 1);
            revenue.getPrintSetup().setFitHeight((short) 0);
            revenue.createFreezePane(0, 4);

            org.apache.poi.xssf.usermodel.XSSFFormulaEvaluator.evaluateAllFormulaCells(wb);
            wb.write(buffer);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=lich-hen-" + from + "_" + to + ".xlsx")
                    .body(buffer.toByteArray());
        }
    }

    private static String sanitizeFormula(String val) {
        if (val == null || val.isEmpty()) return "";
        char c = val.charAt(0);
        return (c == '=' || c == '+' || c == '-' || c == '@') ? "'" + val : val;
    }

    private static String statusVi(AppointmentStatus st) {
        return switch (st) {
            case PENDING -> "Chờ xác nhận";
            case CONFIRMED -> "Đã xác nhận";
            case COMPLETED -> "Hoàn thành khám";
            case CANCELED -> "Đã hủy";
            case EXPIRED -> "Quá hạn";
            case NO_SHOW -> "Vắng mặt";
        };
    }

    private static void setCell(org.apache.poi.ss.usermodel.Row row, int col, String text, XSSFCellStyle style) {
        var cell = row.createCell(col);
        cell.setCellValue(text);
        cell.setCellStyle(style);
    }

    private static void mergeAndBorder(XSSFSheet sheet, CellRangeAddress region, BorderStyle border) {
        sheet.addMergedRegion(region);
        RegionUtil.setBorderTop(border, region, sheet);
        RegionUtil.setBorderBottom(border, region, sheet);
        RegionUtil.setBorderLeft(border, region, sheet);
        RegionUtil.setBorderRight(border, region, sheet);
    }

    private static XSSFCellStyle makeStyle(
            XSSFWorkbook wb, Color bg, Color fg, int fontSizePt, boolean bold,
            HorizontalAlignment align, short dataFormat, boolean bordered) {
        XSSFCellStyle style = wb.createCellStyle();
        var colorMap = new DefaultIndexedColorMap();
        style.setFillForegroundColor(new XSSFColor(bg, colorMap));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(align);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        if (dataFormat != 0) {
            style.setDataFormat(dataFormat);
        }
        if (bordered) {
            style.setBorderTop(BorderStyle.THIN);
            style.setBorderBottom(BorderStyle.THIN);
            style.setBorderLeft(BorderStyle.THIN);
            style.setBorderRight(BorderStyle.THIN);
            var borderCol = new XSSFColor(new Color(148, 163, 184), colorMap);
            style.setTopBorderColor(borderCol);
            style.setBottomBorderColor(borderCol);
            style.setLeftBorderColor(borderCol);
            style.setRightBorderColor(borderCol);
        }
        XSSFFont font = wb.createFont();
        font.setFontName("Times New Roman");
        font.setFontHeightInPoints((short) fontSizePt);
        font.setBold(bold);
        font.setColor(new XSSFColor(fg, colorMap));
        style.setFont(font);
        return style;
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
