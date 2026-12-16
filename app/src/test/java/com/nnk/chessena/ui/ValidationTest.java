package com.nnk.chessena.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.nnk.chessena.ui.screens.auth.AuthViewModel;
import com.nnk.chessena.ui.screens.profile.ProfileViewModel;

import org.junit.Test;

import java.util.Calendar;

/** Kiểm tra dữ liệu nhập ở màn Đăng ký và Đổi mật khẩu (chạy trên JVM, không cần emulator). */
public class ValidationTest {

    private static String register(String user, String email, String pass, String confirm, String year) {
        return AuthViewModel.validate(user, email, pass, confirm, year);
    }

    @Test
    public void validRegistrationPasses() {
        assertNull(register("tester_1", "a@b.com", "123456", "123456", ""));
        assertNull(register("nam.khanh", "nam@gmail.com", "matkhau", "matkhau", "2004"));
    }

    @Test
    public void usernameRules() {
        assertEquals("Tên đăng nhập phải có ít nhất 3 ký tự", register("ab", "a@b.com", "123456", "123456", ""));
        assertNotNull("có dấu tiếng Việt", register("Khánh", "a@b.com", "123456", "123456", ""));
        assertNotNull("có khoảng trắng", register("nam khanh", "a@b.com", "123456", "123456", ""));
        assertNotNull("dài hơn 20 ký tự", register("abcdefghijklmnopqrstu", "a@b.com", "123456", "123456", ""));
    }

    @Test
    public void emailAndPasswordRules() {
        assertEquals("Email không hợp lệ", register("tester", "khong-phai-email", "123456", "123456", ""));
        assertEquals("Mật khẩu phải có ít nhất 6 ký tự", register("tester", "a@b.com", "12345", "12345", ""));
        assertEquals("Mật khẩu nhập lại không khớp", register("tester", "a@b.com", "123456", "123457", ""));
    }

    @Test
    public void birthYearRules() {
        int thisYear = Calendar.getInstance().get(Calendar.YEAR);
        assertNull(register("tester", "a@b.com", "123456", "123456", String.valueOf(thisYear)));
        assertEquals("Năm sinh không hợp lệ", register("tester", "a@b.com", "123456", "123456", String.valueOf(thisYear + 1)));
        assertEquals("Năm sinh không hợp lệ", register("tester", "a@b.com", "123456", "123456", "1899"));
        assertEquals("Năm sinh không hợp lệ", register("tester", "a@b.com", "123456", "123456", "abc"));
    }

    @Test
    public void changePasswordRules() {
        assertNull(ProfileViewModel.validatePasswordChange("123456", "abcdef", "abcdef"));
        assertEquals("Vui lòng nhập mật khẩu hiện tại", ProfileViewModel.validatePasswordChange("", "abcdef", "abcdef"));
        assertEquals("Mật khẩu mới phải có ít nhất 6 ký tự", ProfileViewModel.validatePasswordChange("123456", "abc", "abc"));
        assertEquals("Mật khẩu mới phải khác mật khẩu cũ", ProfileViewModel.validatePasswordChange("123456", "123456", "123456"));
        assertEquals("Mật khẩu nhập lại không khớp", ProfileViewModel.validatePasswordChange("123456", "abcdef", "abcdeg"));
    }
}
