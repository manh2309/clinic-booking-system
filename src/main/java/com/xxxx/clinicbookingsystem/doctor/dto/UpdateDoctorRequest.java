package com.xxxx.clinicbookingsystem.doctor.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UpdateDoctorRequest(
        @NotBlank(message = "Tên bác sĩ không được bỏ trống")
        @Size(min = 4, max = 100, message = "Tên bác sĩ phải từ 4 đến 100 ký tự")
        String fullName,

        @Size(max = 255, message = "Học vị / bằng cấp không được vượt quá 255 ký tự")
        String qualification,

        @Size(max = 1000, message = "Mô tả chuyên môn không được vượt quá 1000 ký tự")
        String description,

        @NotNull(message = "Chuyên khoa không được bỏ trống")
        @Positive(message = "ID chuyên khoa phải lớn hơn 0")
        Long specialtyId
) {}
