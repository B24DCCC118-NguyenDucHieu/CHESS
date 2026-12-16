package com.chess.controller;

import com.chess.dto.RegisterRequest;
import com.chess.exception.ApiException;
import com.chess.model.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import com.chess.service.JwtService;
import com.chess.service.LoginAttemptService;
import jakarta.servlet.http.HttpServletRequest;
import com.chess.service.UserService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final UserService userService;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttempts;

    public AuthController(UserService userService, JwtService jwtService, LoginAttemptService loginAttempts) {
        this.userService = userService;
        this.jwtService = jwtService;
        this.loginAttempts = loginAttempts;
    }

    /**
     * IP thật của client. Trên Render, proxy nối IP client vào CUỐI X-Forwarded-For
     * (các giá trị phía trước do client tự gửi được nên không tin).
     */
    static String clientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            String[] parts = xff.split(",");
            return parts[parts.length - 1].trim();
        }
        return request.getRemoteAddr();
    }

    @PostMapping("/register")
    public Map<String, Object> register(@Valid @RequestBody RegisterRequest req) {
        User saved = userService.register(req);
        String token = jwtService.generateToken(saved.getUsername());

        saved.setPassword((String) null); // tránh lỗi nulltype

        Map<String, Object> res = new HashMap<>();
        res.put("token", token);
        res.put("user", saved);
        return res;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body, HttpServletRequest request) {

        String username = body.get("username");
        String password = body.get("password");
        String ip = clientIp(request);

        long locked = loginAttempts.secondsLocked(username, ip);
        if (locked > 0) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Sai mật khẩu quá nhiều lần. Hãy thử lại sau " + ((locked + 59) / 60) + " phút");
        }

        return userService.login(username, password)
                .map(u -> {
                    loginAttempts.onSuccess(username, ip);
                    u.setPassword((String) null);

                    Map<String, Object> res = new HashMap<>();
                    res.put("token", jwtService.generateToken(u.getUsername()));
                    res.put("user", u);
                    return res;
                })
                .orElseThrow(() -> {
                    loginAttempts.onFailure(username, ip);
                    return new ApiException(HttpStatus.UNAUTHORIZED, "Sai tên đăng nhập hoặc mật khẩu");
                });
    }
}
