package com.chess.service;

import com.chess.dto.RegisterRequest;
import com.chess.dto.UpdateProfileRequest;
import com.chess.exception.ApiException;
import com.chess.model.User;
import com.chess.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Đăng ký / đăng nhập / đổi mật khẩu (repository được giả lập, không cần database). */
class UserServiceTest {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private UserRepository users;
    private UserService service;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        when(users.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        service = new UserService(users);
    }

    private static RegisterRequest registerRequest() {
        RegisterRequest r = new RegisterRequest();
        r.setUsername("  newbie ");
        r.setEmail(" Newbie@Test.COM ");
        r.setPassword("secret1");
        r.setNationality("  ");
        r.setBirthYear(2004);
        return r;
    }

    private User existing(String rawPassword) {
        User u = new User();
        u.setUsername("tester");
        u.setPassword(encoder.encode(rawPassword));
        when(users.findByUsername("tester")).thenReturn(Optional.of(u));
        return u;
    }

    @Test
    void register_serverSetsEloAndRole_andHashesPassword() {
        User u = service.register(registerRequest());

        assertThat(u.getUsername()).isEqualTo("newbie");
        assertThat(u.getEmail()).isEqualTo("newbie@test.com");
        assertThat(u.getElo()).isEqualTo(1200.0);
        assertThat(u.getRole()).isEqualTo("USER");
        assertThat(u.getNationality()).isNull();
        assertThat(u.getBirthYear()).isEqualTo(2004);
        assertThat(u.getPassword()).isNotEqualTo("secret1");
        assertThat(encoder.matches("secret1", u.getPassword())).isTrue();
    }

    @Test
    void register_duplicateUsernameGives409() {
        when(users.existsByUsername("newbie")).thenReturn(true);

        assertThatThrownBy(() -> service.register(registerRequest()))
                .isInstanceOf(ApiException.class)
                .hasMessage("Tên đăng nhập đã có người dùng")
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.CONFLICT);
        verify(users, never()).save(any());
    }

    @Test
    void register_duplicateEmailGives409() {
        when(users.existsByEmail("newbie@test.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(registerRequest()))
                .isInstanceOf(ApiException.class)
                .hasMessage("Email đã được đăng ký");
    }

    @Test
    void login_checksPassword() {
        existing("123456");

        assertThat(service.login(" tester ", "123456")).isPresent();
        assertThat(service.login("tester", "wrong")).isEmpty();
        assertThat(service.login("nobody", "123456")).isEmpty();
        assertThat(service.login(null, "123456")).isEmpty();
    }

    @Test
    void changePassword_wrongCurrentPasswordGives400() {
        existing("123456");

        assertThatThrownBy(() -> service.changePassword("tester", "nope", "abcdef"))
                .isInstanceOf(ApiException.class)
                .hasMessage("Mật khẩu hiện tại không đúng")
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        verify(users, never()).save(any());
    }

    @Test
    void changePassword_samePasswordIsRejected() {
        existing("123456");

        assertThatThrownBy(() -> service.changePassword("tester", "123456", "123456"))
                .isInstanceOf(ApiException.class)
                .hasMessage("Mật khẩu mới phải khác mật khẩu cũ");
    }

    @Test
    void changePassword_success() {
        User u = existing("123456");

        service.changePassword("tester", "123456", "abcdef");

        assertThat(encoder.matches("abcdef", u.getPassword())).isTrue();
        assertThat(encoder.matches("123456", u.getPassword())).isFalse();
        verify(users).save(u);
    }

    private static UpdateProfileRequest profile(String email, String nationality, Integer year) {
        UpdateProfileRequest r = new UpdateProfileRequest();
        r.setEmail(email);
        r.setNationality(nationality);
        r.setBirthYear(year);
        return r;
    }

    @Test
    void updateProfile_savesTrimmedValues() {
        User u = existing("123456");
        u.setEmail("old@test.com");

        service.updateProfile("tester", profile(" New@Test.com ", " Việt Nam ", 2003));

        assertThat(u.getEmail()).isEqualTo("new@test.com");
        assertThat(u.getNationality()).isEqualTo("Việt Nam");
        assertThat(u.getBirthYear()).isEqualTo(2003);
        verify(users).save(u);
    }

    @Test
    void updateProfile_keepingOwnEmailIsAllowed() {
        User u = existing("123456");
        u.setEmail("me@test.com");
        when(users.existsByEmail("me@test.com")).thenReturn(true); // chính là email của mình

        service.updateProfile("tester", profile("ME@test.com", "", null));

        assertThat(u.getNationality()).isNull();
        verify(users).save(u);
    }

    @Test
    void updateProfile_emailOfSomeoneElseGives409() {
        User u = existing("123456");
        u.setEmail("me@test.com");
        when(users.existsByEmail("taken@test.com")).thenReturn(true);

        assertThatThrownBy(() -> service.updateProfile("tester", profile("taken@test.com", null, null)))
                .isInstanceOf(ApiException.class)
                .hasMessage("Email đã được đăng ký");
        verify(users, never()).save(any());
    }

    @Test
    void updateProfile_futureBirthYearIsRejected() {
        existing("123456");
        int next = java.time.Year.now().getValue() + 1;

        assertThatThrownBy(() -> service.updateProfile("tester", profile("a@test.com", null, next)))
                .isInstanceOf(ApiException.class)
                .hasMessage("Năm sinh không hợp lệ");
    }
}
