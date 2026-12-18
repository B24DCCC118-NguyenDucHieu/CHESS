package com.chess.controller;

import com.chess.dto.ChangePasswordRequest;
import com.chess.dto.UpdateProfileRequest;
import com.chess.exception.ApiException;
import org.springframework.http.HttpStatus;
import com.chess.model.User;
import com.chess.service.UserService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    /** Đổi mật khẩu của chính người đang đăng nhập (lấy tên từ JWT, không nhận từ client). */
    @PostMapping("/change-password")
    public Map<String, String> changePassword(Authentication auth, @Valid @RequestBody ChangePasswordRequest req) {
        userService.changePassword(auth.getName(), req.getOldPassword(), req.getNewPassword());
        return Map.of("message", "Đã đổi mật khẩu");
    }

    /** Thông tin đầy đủ của người đang đăng nhập (mật khẩu không bao giờ được gửi ra, xem User). */
    @GetMapping("/me")
    public ResponseEntity<?> getMyInfo(Authentication auth) {
        User user = userService.findByUsername(auth.getName());
        if (user == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập đã hết hạn");
        }
        return ResponseEntity.ok(user);
    }

    /** Sửa email / quốc tịch / năm sinh của chính mình. */
    @PutMapping("/me")
    public User updateMyInfo(Authentication auth, @Valid @RequestBody UpdateProfileRequest req) {
        return userService.updateProfile(auth.getName(), req);
    }
}
