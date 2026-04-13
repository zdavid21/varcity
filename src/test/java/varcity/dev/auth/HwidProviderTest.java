package varcity.dev.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

final class HwidProviderTest {
    @Test
    void shaIsDeterministic() {
        String one = HwidProvider.sha256Hex("abc");
        String two = HwidProvider.sha256Hex("abc");
        assertEquals(one, two);
        assertEquals(64, one.length());
    }

    @Test
    void normalizeHandlesNullAndWhitespace() {
        assertEquals("", HwidProvider.normalizeNullable(null));
        assertEquals("ABC", HwidProvider.normalizeNullable("  abc  "));
        assertNotEquals("abc", HwidProvider.normalizeNullable("abc"));
    }
}
