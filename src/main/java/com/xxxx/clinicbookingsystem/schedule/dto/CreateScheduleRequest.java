package com.xxxx.clinicbookingsystem.schedule.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record CreateScheduleRequest(
        @NotNull(message = "Thời gian bắt đầu không được bỏ trống") LocalDateTime startAt,
        @NotNull(message = "Thời gian kết thúc không được bỏ trống") LocalDateTime endAt
) {}
