package com.xxxx.clinicbookingsystem.appointment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AppointmentReasonRequest(
        @NotBlank(message = "Lý do không được bỏ trống")
        @Size(max = 500, message = "Lý do không được vượt quá 500 ký tự")
        String reason) {}
