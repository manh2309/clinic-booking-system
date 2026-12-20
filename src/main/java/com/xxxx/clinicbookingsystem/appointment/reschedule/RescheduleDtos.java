package com.xxxx.clinicbookingsystem.appointment.reschedule;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public class RescheduleDtos {
    public record Create(
            @NotNull(message = "Khung giờ đề xuất không được bỏ trống") @Positive(message = "Mã khung giờ phải lớn hơn 0") Long slotId,
            @NotBlank(message = "Lý do đổi lịch không được bỏ trống") @Size(max = 500, message = "Lý do đổi lịch không được vượt quá 500 ký tự") String reason,
            @NotNull(message = "Thời hạn xác nhận không được bỏ trống") LocalDateTime expiresAt) {}
    public record Response(Long id, Long appointmentId, Long targetSlotId, LocalDateTime targetStartAt,
                           LocalDateTime targetEndAt, String reason, RescheduleProposal.Status status,
                           LocalDateTime expiresAt, LocalDateTime respondedAt, Long proposedBy,
                           LocalDateTime createdAt, Long replacementAppointmentId) {}
}
