package utils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KeyStorageTest {

    @TempDir
    Path dir;

    @Test
    void reloadsTheSameKeys() throws Exception {
        Path folder = dir.resolve("keys");

        KeyPair created = KeyStorage.loadOrCreate(folder);
        KeyPair loaded = KeyStorage.loadOrCreate(folder);

        assertArrayEquals(created.getPublic().getEncoded(), loaded.getPublic().getEncoded());
        byte[] data = "data".getBytes(StandardCharsets.UTF_8);
        byte[] signature = PackSignature.sign(data, loaded.getPrivate());
        assertTrue(PackSignature.verify(data, signature, created.getPublic()));
    }

    @Test
    void doesNotReplaceALonelyKey() throws Exception {
        KeyStorage.loadOrCreate(dir);
        Files.delete(dir.resolve("public.key"));
        byte[] before = Files.readAllBytes(dir.resolve("private.key"));

        assertThrows(IOException.class, () -> KeyStorage.loadOrCreate(dir));

        assertArrayEquals(before, Files.readAllBytes(dir.resolve("private.key")));
    }
}
