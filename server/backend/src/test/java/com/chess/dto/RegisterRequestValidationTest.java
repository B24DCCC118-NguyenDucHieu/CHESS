package com.chess.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Các ràng buộc @Valid của form đăng ký (giống kiểm tra phía app trong AuthViewModel). */
class RegisterRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void init() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void close() {
        factory.close();
    }

    private static RegisterRequest valid() {
        RegisterRequest r = new RegisterRequest();
        r.setUsername("tester_1.a");
        r.setEmail("tester@test.com");
        r.setPassword("123456");
        r.setNationality("Việt Nam");
        r.setBirthYear(2004);
        return r;
    }

    private static Set<String> errors(RegisterRequest r) {
        return validator.validate(r).stream().map(ConstraintViolation::getMessage).collect(Collectors.toSet());
    }

    @Test
    void validRequestPasses() {
        assertThat(errors(valid())).isEmpty();
    }

    @Test
    void usernameRules() {
        for (String bad : new String[]{"ab", "tên_có_dấu", "has space", "a".repeat(21), "x<y"}) {
            RegisterRequest r = valid();
            r.setUsername(bad);
            assertThat(errors(r)).as(bad).isNotEmpty();
        }
    }

    @Test
    void passwordLength() {
        RegisterRequest r = valid();
        r.setPassword("12345");
        assertThat(errors(r)).containsExactly("Mật khẩu phải có 6–72 ký tự");
        r.setPassword("x".repeat(73));
        assertThat(errors(r)).containsExactly("Mật khẩu phải có 6–72 ký tự");
    }

    @Test
    void emailAndBirthYear() {
        RegisterRequest r = valid();
        r.setEmail("not-an-email");
        r.setBirthYear(1800);
        assertThat(errors(r)).containsExactlyInAnyOrder("Email không hợp lệ", "Năm sinh không hợp lệ");
    }

    @Test
    void optionalFieldsMayBeEmpty() {
        RegisterRequest r = valid();
        r.setNationality(null);
        r.setBirthYear(null);
        assertThat(errors(r)).isEmpty();
    }
}
