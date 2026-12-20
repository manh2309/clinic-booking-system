package com.xxxx.clinicbookingsystem.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class AccountRegisterRequest {
    @NotBlank(message = "Tên đăng nhập không được bỏ trống")
    @Size(min = 4, max = 50, message = "Tên đăng nhập phải từ 4 đến 50 ký tự")
    private String username;
    @NotBlank(message = "Họ và tên không được bỏ trống")
    @Size(min = 4, max = 100, message = "Họ và tên phải từ 4 đến 100 ký tự")
    private String fullName;
    @NotBlank(message = "Mật khẩu không được bỏ trống")
    @Size(min = 8, max = 64, message = "Mật khẩu phải từ 8 đến 64 ký tự")
    private String password;
    @NotBlank(message = "Địa chỉ email không được bỏ trống")
    @Email(message = "Địa chỉ email không đúng định dạng")
    @Size(max = 100, message = "Địa chỉ email không được vượt quá 100 ký tự")
    private String email;
    @Pattern(regexp = "^$|^[0-9+]{9,15}$", message = "Số điện thoại không đúng định dạng (9 đến 15 chữ số)")
    private String phone;
}
