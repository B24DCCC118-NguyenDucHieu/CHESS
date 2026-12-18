package com.chess.service;

import com.chess.model.User;
import com.chess.dto.RegisterRequest;
import com.chess.dto.UpdateProfileRequest;
import com.chess.exception.ApiException;
import org.springframework.http.HttpStatus;
import com.chess.dto.PlayerRankingDTO;
import com.chess.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {  

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    // -------- REGISTER --------
    public User register(RegisterRequest req) {
        String username = req.getUsername().trim();
        String email = req.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsername(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "Tên đăng nhập đã có người dùng");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email đã được đăng ký");
        }

        // Elo và quyền luôn do server đặt, không lấy từ dữ liệu client gửi lên
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(encoder.encode(req.getPassword()));
        String nationality = req.getNationality();
        user.setNationality(nationality == null || nationality.isBlank() ? null : nationality.trim());
        user.setBirthYear(req.getBirthYear());
        user.setElo(1200.0);
        user.setRole("USER");
        return userRepository.save(user);
    }
 
    // -------- LOGIN --------
    public Optional<User> login(String username, String rawPassword) {
        if (username == null || rawPassword == null) return Optional.empty();

        Optional<User> foundUser = userRepository.findByUsername(username.trim());

        if (foundUser.isEmpty()) return Optional.empty();

        User user = foundUser.get();

        // verify password
        if (encoder.matches(rawPassword, user.getPassword())) {
            return Optional.of(user);
        }

        return Optional.empty();
    }

    // -------- ĐỔI MẬT KHẨU --------
    public void changePassword(String username, String oldPassword, String newPassword) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập đã hết hạn"));
        if (!encoder.matches(oldPassword, user.getPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Mật khẩu hiện tại không đúng");
        }
        if (oldPassword.equals(newPassword)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Mật khẩu mới phải khác mật khẩu cũ");
        }
        user.setPassword(encoder.encode(newPassword));
        userRepository.save(user);
    }

    // -------- SỬA HỒ SƠ --------
    public User updateProfile(String username, UpdateProfileRequest req) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập đã hết hạn"));
        String email = req.getEmail().trim().toLowerCase();
        if (!email.equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email đã được đăng ký");
        }
        int thisYear = java.time.Year.now().getValue();
        if (req.getBirthYear() != null && req.getBirthYear() > thisYear) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Năm sinh không hợp lệ");
        }
        String nationality = req.getNationality();
        user.setEmail(email);
        user.setNationality(nationality == null || nationality.isBlank() ? null : nationality.trim());
        user.setBirthYear(req.getBirthYear());
        return userRepository.save(user);
    }

    public User findByUsername(String username) {
      return userRepository.findByUsername(username).orElse(null);
    }

    public List<PlayerRankingDTO> getTopPlayers() {
      return userRepository.findTopPlayers();  
    }

}
