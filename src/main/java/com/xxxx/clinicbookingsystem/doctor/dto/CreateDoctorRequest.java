package com.xxxx.clinicbookingsystem.doctor.dto;

import jakarta.validation.constraints.*;

public record CreateDoctorRequest(
        @NotBlank(message = "Tên đăng nhập không được bỏ trống")
        @Size(min = 4, max = 50, message = "Tên đăng nhập phải từ 4 đến 50 ký tự") String username,
        @NotBlank(message = "Mật khẩu không được bỏ trống")
        @Size(min = 8, max = 64, message = "Mật khẩu phải từ 8 đến 64 ký tự") String password,
        @NotBlank(message = "Địa chỉ email không được bỏ trống")
        @Email(message = "Địa chỉ email không đúng định dạng")
        @Size(max = 100, message = "Địa chỉ email không được vượt quá 100 ký tự") String email,
        @Pattern(regexp = "^$|^[0-9+]{9,15}$", message = "Số điện thoại không đúng định dạng (9 đến 15 chữ số)") String phone,
        @NotBlank(message = "Họ và tên bác sĩ không được bỏ trống")
        @Size(max = 100, message = "Họ và tên bác sĩ không được vượt quá 100 ký tự") String fullName,
        @Size(max = 255, message = "Học vị / bằng cấp không được vượt quá 255 ký tự") String qualification,
        @Size(max = 1000, message = "Mô tả chuyên môn không được vượt quá 1000 ký tự") String description,
        @NotNull(message = "Chuyên khoa không được bỏ trống") Long specialtyId
) {}
