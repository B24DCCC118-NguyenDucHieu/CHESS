package com.chess.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Dữ liệu đăng ký. Chỉ nhận các trường người dùng được phép điền
 * (không có elo, role, id) để không ai tự đặt Elo / quyền khi đăng ký.
 */
@Getter @Setter
public class RegisterRequest {

    @NotBlank(message = "Vui lòng nhập tên đăng nhập")
    @Pattern(regexp = "^[A-Za-z0-9_.]{3,20}$",
            message = "Tên đăng nhập dài 3–20 ký tự, chỉ gồm chữ không dấu, số, dấu _ hoặc .")
    private String username;

    @NotBlank(message = "Vui lòng nhập email")
    @Email(message = "Email không hợp lệ")
    @Size(max = 100, message = "Email quá dài")
    private String email;

    @NotBlank(message = "Vui lòng nhập mật khẩu")
    @Size(min = 6, max = 72, message = "Mật khẩu phải có 6–72 ký tự")
    private String password;

    @Size(max = 50, message = "Quốc tịch quá dài")
    private String nationality;

    @Min(value = 1900, message = "Năm sinh không hợp lệ")
    @Max(value = 2100, message = "Năm sinh không hợp lệ")
    private Integer birthYear;
}
