package com.nnk.chessena.ui;

import com.nnk.chessena.R;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.nnk.chessena.ui.screens.auth.AuthViewModel;
import com.nnk.chessena.ui.screens.profile.ProfileViewModel;

import org.junit.Test;

import java.util.Calendar;

/** Kiểm tra dữ liệu nhập ở màn Đăng ký và Đổi mật khẩu (chạy trên JVM, không cần emulator). */
public class ValidationTest {

    private static Integer register(String user, String email, String pass, String confirm, String year) {
        return AuthViewModel.validate(user, email, pass, confirm, year);
    }

    @Test
    public void validRegistrationPasses() {
        assertNull(register("tester_1", "a@b.com", "123456", "123456", ""));
        assertNull(register("nam.khanh", "nam@gmail.com", "matkhau", "matkhau", "2004"));
    }

    @Test
    public void usernameRules() {
        assertEquals(Integer.valueOf(R.string.val_username_short), register("ab", "a@b.com", "123456", "123456", ""));
        assertNotNull("có dấu tiếng Việt", register("Khánh", "a@b.com", "123456", "123456", ""));
        assertNotNull("có khoảng trắng", register("nam khanh", "a@b.com", "123456", "123456", ""));
        assertNotNull("dài hơn 20 ký tự", register("abcdefghijklmnopqrstu", "a@b.com", "123456", "123456", ""));
    }

    @Test
    public void emailAndPasswordRules() {
        assertEquals(Integer.valueOf(R.string.val_email), register("tester", "khong-phai-email", "123456", "123456", ""));
        assertEquals(Integer.valueOf(R.string.val_password_short), register("tester", "a@b.com", "12345", "12345", ""));
        assertEquals(Integer.valueOf(R.string.val_password_mismatch), register("tester", "a@b.com", "123456", "123457", ""));
    }

    @Test
    public void birthYearRules() {
        int thisYear = Calendar.getInstance().get(Calendar.YEAR);
        assertNull(register("tester", "a@b.com", "123456", "123456", String.valueOf(thisYear)));
        assertEquals(Integer.valueOf(R.string.val_birth_year), register("tester", "a@b.com", "123456", "123456", String.valueOf(thisYear + 1)));
        assertEquals(Integer.valueOf(R.string.val_birth_year), register("tester", "a@b.com", "123456", "123456", "1899"));
        assertEquals(Integer.valueOf(R.string.val_birth_year), register("tester", "a@b.com", "123456", "123456", "abc"));
    }

    @Test
    public void changePasswordRules() {
        assertNull(ProfileViewModel.validatePasswordChange("123456", "abcdef", "abcdef"));
        assertEquals(Integer.valueOf(R.string.val_current_password), ProfileViewModel.validatePasswordChange("", "abcdef", "abcdef"));
        assertEquals(Integer.valueOf(R.string.val_new_password_short), ProfileViewModel.validatePasswordChange("123456", "abc", "abc"));
        assertEquals(Integer.valueOf(R.string.val_new_password_same), ProfileViewModel.validatePasswordChange("123456", "123456", "123456"));
        assertEquals(Integer.valueOf(R.string.val_password_mismatch), ProfileViewModel.validatePasswordChange("123456", "abcdef", "abcdeg"));
    }
}
