package domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import utils.PackSignature;

class PackTest {

    private static final String METADATA = """
            {
              "name": "Portal 2",
              "steamId": 620,
              "hash": "92359bb294288000958de4f1f20d5778681b14bfe2f0868104f79230942a6984",
              "exePath": "bin/portal2.exe",
              "args": ["-novid"],
              "compression": "ZSTD"
            }
            """;

    @TempDir
    Path dir;

    @Test
    void opensValidPack() throws Exception {
        Path file = createPack(signedEntries());

        try (Pack pack = Pack.open(file);
             InputStream content = pack.openContent()) {
            assertEquals("Portal 2", pack.metadata().name());
            assertNotNull(pack.publicKey());
            List<Long> progress = new ArrayList<>();
            assertTrue(pack.verifyContent(progress::add));
            assertEquals(pack.contentSize(), progress.getLast());
            assertEquals("conteudo", new String(content.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void rejectsPackWithoutMetadata() throws Exception {
        assertRejectedWithout("metadata.json");
    }

    @Test
    void rejectsPackWithoutContent() throws Exception {
        assertRejectedWithout("game.content");
    }

    @Test
    void rejectsPackWithoutSignature() throws Exception {
        assertRejectedWithout("metadata.sig");
    }

    @Test
    void rejectsPackWithoutPublicKey() throws Exception {
        assertRejectedWithout("pack.pub");
    }

    @Test
    void rejectsTamperedMetadata() throws Exception {
        Map<String, byte[]> entries = signedEntries();
        // Altera o JSON depois de assinado
        entries.put("metadata.json", bytes(METADATA.replace("portal2.exe", "virus.exe")));
        Path file = createPack(entries);

        assertThrows(IOException.class, () -> Pack.open(file));
    }

    @Test
    void detectsTamperedContent() throws Exception {
        Map<String, byte[]> entries = signedEntries();
        entries.put("game.content", bytes("virus"));
        Path file = createPack(entries);

        try (Pack pack = Pack.open(file)) {
            assertFalse(pack.verifyContent(bytesRead -> { }));
        }
    }

    private void assertRejectedWithout(String name) throws Exception {
        Map<String, byte[]> entries = signedEntries();
        entries.remove(name);
        Path file = createPack(entries);

        assertThrows(IOException.class, () -> Pack.open(file));
    }

    // Entradas de um pack válido, assinado com um par de chaves novo
    private static Map<String, byte[]> signedEntries() throws GeneralSecurityException {
        KeyPair keys = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        byte[] json = bytes(METADATA);

        Map<String, byte[]> entries = new HashMap<>();
        entries.put("metadata.json", json);
        entries.put("metadata.sig", PackSignature.sign(json, keys.getPrivate()));
        entries.put("pack.pub", keys.getPublic().getEncoded());
        entries.put("game.content", bytes("conteudo"));
        return entries;
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    // Cria um zip temporário com as entradas dadas (nome -> bytes)
    private Path createPack(Map<String, byte[]> entries) throws IOException {
        Path file = dir.resolve("test.pack");
        try (OutputStream out = Files.newOutputStream(file);
             ZipOutputStream zip = new ZipOutputStream(out)) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
        return file;
    }
}
