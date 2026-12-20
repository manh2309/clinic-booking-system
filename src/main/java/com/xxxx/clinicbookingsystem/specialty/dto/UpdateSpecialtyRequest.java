package com.xxxx.clinicbookingsystem.specialty.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateSpecialtyRequest(
        @NotBlank(message = "Tên chuyên khoa không được bỏ trống")
        @Size(max = 100, message = "Tên chuyên khoa không được vượt quá 100 ký tự")
        String name,

        @Size(max = 1000, message = "Mô tả chuyên khoa không được vượt quá 1000 ký tự")
        String description
) {}