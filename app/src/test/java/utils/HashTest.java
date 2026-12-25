package utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class HashTest {

    // SHA-256 of "abc", the reference value published in the standard
    private static final String ABC = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";

    @Test
    void calculatesSha256() throws IOException {
        assertEquals(ABC, Hash.sha256(stream("abc")));
    }

    @Test
    void acceptsMatchingHashInAnyCase() throws IOException {
        assertTrue(Hash.check(ABC.toUpperCase(), stream("abc")));
    }

    @Test
    void rejectsDifferentContent() throws IOException {
        assertFalse(Hash.check(ABC, stream("abd")));
    }

    private static InputStream stream(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }
}
