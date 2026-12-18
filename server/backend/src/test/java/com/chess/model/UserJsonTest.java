package com.chess.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Mật khẩu (mã băm) không được lộ ra khi trả User về cho app. */
class UserJsonTest {

    @Test
    void passwordIsNeverSerialized() throws Exception {
        User u = new User();
        u.setUsername("tester");
        u.setEmail("t@test.com");
        u.setPassword("$2a$10$hash");

        String json = new ObjectMapper().writeValueAsString(u);

        assertThat(json).contains("\"username\":\"tester\"").doesNotContain("password").doesNotContain("$2a$");
        assertThat(u.toString()).doesNotContain("$2a$");
    }
}
