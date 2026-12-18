package com.nnk.chessena.ui;

import com.nnk.chessena.R;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.nnk.chessena.ui.screens.profile.ProfileViewModel;

import org.junit.Test;

/** Kiểm tra form sửa hồ sơ phía app (giống ràng buộc của server). */
public class ProfileValidationTest {

    @Test
    public void validProfile() {
        assertNull(ProfileViewModel.validateProfile("a@b.com", "Việt Nam", "2004", 2026));
        assertNull(ProfileViewModel.validateProfile(" a@b.com ", "", "", 2026));
    }

    @Test
    public void invalidProfile() {
        assertEquals(Integer.valueOf(R.string.val_email), ProfileViewModel.validateProfile("abc", "", "", 2026));
        assertEquals(Integer.valueOf(R.string.val_birth_year), ProfileViewModel.validateProfile("a@b.com", "", "2027", 2026));
        assertEquals(Integer.valueOf(R.string.val_birth_year), ProfileViewModel.validateProfile("a@b.com", "", "18x9", 2026));
        assertEquals(Integer.valueOf(R.string.val_nationality_long), ProfileViewModel.validateProfile("a@b.com", "x".repeat(51), "", 2026));
    }
}
