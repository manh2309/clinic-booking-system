package com.xxxx.clinicbookingsystem.medical.dto;

import jakarta.validation.constraints.*;

public record MedicalRecordRequest(
        @NotBlank(message = "Chẩn đoán không được bỏ trống") @Size(max = 5000, message = "Chẩn đoán không được vượt quá 5000 ký tự") String diagnosis,
        @Size(max = 5000, message = "Ghi nhận khi khám không được vượt quá 5000 ký tự") String examinationNotes,
        @Size(max = 5000, message = "Hướng dẫn điều trị không được vượt quá 5000 ký tự") String treatmentAdvice) {}
