package com.engage.auth.service;

import com.engage.common.exception.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginAttemptServiceTest {

    @Test
    void blocksAfterRepeatedFailures() {
        LoginAttemptService service = new LoginAttemptService();
        for (int i = 0; i < 8; i++) {
            service.recordFailure("127.0.0.1");
        }
        assertThrows(ApiException.class, () -> service.check("127.0.0.1"));
    }

    @Test
    void resetClearsFailures() {
        LoginAttemptService service = new LoginAttemptService();
        for (int i = 0; i < 8; i++) {
            service.recordFailure("10.0.0.1");
        }
        service.reset("10.0.0.1");
        assertDoesNotThrow(() -> service.check("10.0.0.1"));
    }
}
