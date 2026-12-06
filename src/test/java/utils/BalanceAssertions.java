package utils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public final class BalanceAssertions {

    private BalanceAssertions() {
    }

    public static void assertBalanceEquals(BigDecimal expected, BigDecimal actual) {
        assertNotNull(actual, "Balance must not be null");

        assertEquals(0, expected.compareTo(actual),
                () -> "Expected balance: " + expected + ", actual balance: " + actual);
    }
}