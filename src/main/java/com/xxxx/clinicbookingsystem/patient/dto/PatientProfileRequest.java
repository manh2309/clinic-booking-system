package com.xxxx.clinicbookingsystem.patient.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record PatientProfileRequest(
        @NotBlank(message = "Họ và tên không được bỏ trống")
        @Size(min = 4, max = 100, message = "Họ và tên phải từ 4 đến 100 ký tự") String fullName,
        @PastOrPresent(message = "Ngày sinh không được nằm trong tương lai") LocalDate dateOfBirth,
        @Size(max = 20, message = "Giới tính không được vượt quá 20 ký tự")
        @Pattern(
                regexp = "MALE|FEMALE|OTHER",
                message = "Giới tính phải là MALE, FEMALE hoặc OTHER"
        )
        String gender,
        @NotBlank(message = "Địa chỉ email không được bỏ trống")
        @Email(message = "Địa chỉ email không đúng định dạng")
        @Size(max = 100, message = "Địa chỉ email không được vượt quá 100 ký tự") String email,
        @Pattern(regexp = "^$|^[0-9+]{9,15}$", message = "Số điện thoại không đúng định dạng (9 đến 15 chữ số)") String phone,
        @Size(max = 500, message = "Địa chỉ không được vượt quá 500 ký tự") String address
) {}
