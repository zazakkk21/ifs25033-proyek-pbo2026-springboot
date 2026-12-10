package org.delcom.ifs25033springbootkepanitiaan;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@ActiveProfiles("test")
class AppTests {
    @Test
    void contextLoads() {
        // Sengaja kosong: @SpringBootTest memverifikasi konteks berhasil dimuat.
    }
}
