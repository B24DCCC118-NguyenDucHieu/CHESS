package com.chess.service;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

/** Khoá tạm khi đăng nhập sai nhiều lần (đồng hồ giả để không phải chờ thật). */
class LoginAttemptServiceTest {

    private final AtomicLong now = new AtomicLong(1_000_000L);
    private final LoginAttemptService service = new LoginAttemptService(now::get);

    private void fail(int times) {
        for (int i = 0; i < times; i++) service.onFailure("Tester", "1.2.3.4");
    }

    @Test
    void locksAfterMaxFailures() {
        fail(LoginAttemptService.MAX_FAILURES - 1);
        assertThat(service.secondsLocked("tester", "1.2.3.4")).isZero();

        fail(1);
        assertThat(service.secondsLocked("tester", "1.2.3.4")).isEqualTo(300);
        assertThat(service.secondsLocked(" TESTER ", "1.2.3.4")).as("không phân biệt hoa thường").isPositive();
    }

    @Test
    void lockIsPerIpAndPerUser() {
        fail(LoginAttemptService.MAX_FAILURES);
        assertThat(service.secondsLocked("tester", "5.6.7.8")).isZero();
        assertThat(service.secondsLocked("other", "1.2.3.4")).isZero();
    }

    @Test
    void lockExpires() {
        fail(LoginAttemptService.MAX_FAILURES);
        now.addAndGet(LoginAttemptService.LOCK_MILLIS + 1);
        assertThat(service.secondsLocked("tester", "1.2.3.4")).isZero();
    }

    @Test
    void successResetsCounter() {
        fail(LoginAttemptService.MAX_FAILURES - 1);
        service.onSuccess("tester", "1.2.3.4");
        fail(1);
        assertThat(service.secondsLocked("tester", "1.2.3.4")).isZero();
    }

    @Test
    void oldFailuresAreForgotten() {
        fail(LoginAttemptService.MAX_FAILURES - 1);
        now.addAndGet(LoginAttemptService.WINDOW_MILLIS + 1);
        fail(1);
        assertThat(service.secondsLocked("tester", "1.2.3.4")).isZero();
    }
}
