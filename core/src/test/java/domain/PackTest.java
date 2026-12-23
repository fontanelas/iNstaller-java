package domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PackTest {

    private static final String METADATA = """
            {
              "name": "Portal 2",
              "steamId": 620,
              "hash": "abc",
              "exePath": "bin/portal2.exe",
              "args": ["-novid"],
              "compression": "ZSTD"
            }
            """;

    @TempDir
    Path dir;

    @Test
    void opensValidPack() throws IOException {
        Path file = createPack(Map.of("metadata.json", METADATA, "game.content", "conteudo"));

        try (Pack pack = Pack.open(file);
             InputStream content = pack.openContent()) {
            assertEquals("Portal 2", pack.metadata().name());
            assertEquals("conteudo", new String(content.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void rejectsPackWithoutMetadata() throws IOException {
        Path file = createPack(Map.of("game.content", "conteudo"));

        assertThrows(IOException.class, () -> Pack.open(file));
    }

    @Test
    void rejectsPackWithoutContent() throws IOException {
        Path file = createPack(Map.of("metadata.json", METADATA));

        assertThrows(IOException.class, () -> Pack.open(file));
    }

    // Cria um zip temporário com as entradas dadas (nome -> texto)
    private Path createPack(Map<String, String> entries) throws IOException {
        Path file = dir.resolve("test.pack");
        try (OutputStream out = Files.newOutputStream(file);
             ZipOutputStream zip = new ZipOutputStream(out)) {
            for (Map.Entry<String, String> entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return file;
    }
}
