package com.poly.quanlyamnhac.register;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Fast CI smoke check: destructive integration tests stay disabled without an isolated test DB. */
@Tag("smoke")
class CiSmokeTest {
    @Test
    void khongChoPhepSuiteXoaDuLieuChayKhiChuaCauHinhDbTest() {
        assertFalse(TestEnv.isIsolatedTestDatabase(),
                "CI smoke job must not point destructive registration tests at a database");
    }
}
