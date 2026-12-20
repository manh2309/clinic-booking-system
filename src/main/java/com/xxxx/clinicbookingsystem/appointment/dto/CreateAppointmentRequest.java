package com.xxxx.clinicbookingsystem.appointment.dto;

import jakarta.validation.constraints.NotNull;

public record CreateAppointmentRequest(@NotNull(message = "Khung giờ khám không được bỏ trống") Long slotId) {}
