package com.chess.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Sửa hồ sơ: chỉ các trường người dùng được tự đổi (không có tên đăng nhập, Elo, quyền). */
@Getter @Setter
public class UpdateProfileRequest {
    @NotBlank(message = "Vui lòng nhập email")
    @Email(message = "Email không hợp lệ")
    @Size(max = 100, message = "Email quá dài")
    private String email;

    @Size(max = 50, message = "Quốc tịch quá dài")
    private String nationality;

    @Min(value = 1900, message = "Năm sinh không hợp lệ")
    @Max(value = 2100, message = "Năm sinh không hợp lệ")
    private Integer birthYear;
}
