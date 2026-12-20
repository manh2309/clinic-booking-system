package com.xxxx.clinicbookingsystem.schedule.planning;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
public final class PlanningDtos  {
    private PlanningDtos()  {
    }
    public record WeeklyRequest(
            @Min(value = 1, message = "Thứ trong tuần phải từ 1 đến 7") @Max(value = 7, message = "Thứ trong tuần phải từ 1 đến 7") int dayOfWeek,
            @NotNull(message = "Giờ bắt đầu không được bỏ trống") LocalTime startTime,
            @NotNull(message = "Giờ kết thúc không được bỏ trống") LocalTime endTime,
            @NotNull(message = "Ngày bắt đầu hiệu lực không được bỏ trống") LocalDate effectiveFrom,
            @NotNull(message = "Ngày kết thúc hiệu lực không được bỏ trống") LocalDate effectiveTo) {
    }
    public record TimeWindow(
            @NotNull(message = "Giờ bắt đầu ca không được bỏ trống") LocalTime startTime,
            @NotNull(message = "Giờ kết thúc ca không được bỏ trống") LocalTime endTime) {}
    public record WeeklyBatchRequest(
            @NotEmpty(message = "Vui lòng chọn ít nhất một thứ trong tuần") @Size(max = 7, message = "Tối đa 7 ngày trong tuần")
            Set<@NotNull(message = "Thứ trong tuần không hợp lệ") @Min(value = 1, message = "Thứ trong tuần phải từ 1 đến 7") @Max(value = 7, message = "Thứ trong tuần phải từ 1 đến 7") Integer> daysOfWeek,
            @NotEmpty(message = "Vui lòng cấu hình ít nhất một khung giờ làm việc") @Size(max = 8, message = "Tối đa 8 khung giờ mỗi ngày")
            List<@NotNull(message = "Khung giờ không hợp lệ") @jakarta.validation.Valid TimeWindow> windows,
            @NotNull(message = "Ngày bắt đầu hiệu lực không được bỏ trống") LocalDate effectiveFrom,
            @NotNull(message = "Ngày kết thúc hiệu lực không được bỏ trống") LocalDate effectiveTo) {}
    public record WeeklyBatchResult(int added, int skipped, int created, List<String> conflicts) {}
    public record WeeklyResponse(Long id,int dayOfWeek,LocalTime startTime,LocalTime endTime,LocalDate effectiveFrom,LocalDate effectiveTo,boolean active)  {
    }
    public record LeaveRequest(
            @NotNull(message = "Thời gian bắt đầu nghỉ không được bỏ trống") LocalDateTime startAt,
            @NotNull(message = "Thời gian kết thúc nghỉ không được bỏ trống") LocalDateTime endAt,
            @NotBlank(message = "Lý do xin nghỉ không được bỏ trống") @Size(max = 500, message = "Lý do xin nghỉ không được vượt quá 500 ký tự") String reason) {
    }
    public record ReviewRequest(
            @NotBlank(message = "Quyết định xét duyệt không được bỏ trống") String decision,
            boolean confirmCancellation,
            @NotBlank(message = "Ghi chú xét duyệt không được bỏ trống") @Size(max = 500, message = "Ghi chú xét duyệt không được vượt quá 500 ký tự") String reason) {
    }
    public record LeaveResponse(Long id,Long doctorId,String doctorName,LocalDateTime startAt,LocalDateTime endAt,String reason,String status,Long reviewedBy,LocalDateTime reviewedAt,String reviewReason)  {
    }
    public record Affected(Long appointmentId,Long patientAccountId,String patientName,String patientPhone,LocalDateTime startAt,String status,Long contactId,LocalDateTime contactedAt)  {
    }
    public record GenerationResult(int created,List<String> conflicts)  {
    }
}
