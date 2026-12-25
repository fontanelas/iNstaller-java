package compression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.luben.zstd.ZstdOutputStream;

class ZSTDExtractorTest {

    @TempDir
    Path dir;

    @Test
    void extractsFilesAndFolders() throws IOException {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("leiame.txt", "ola");
        files.put("bin/jogo.exe", "conteudo do jogo");
        Path destDir = dir.resolve("jogo");

        new ZSTDExtractor().extractFile(createTarZst(files), destDir);

        assertEquals("ola", Files.readString(destDir.resolve("leiame.txt")));
        assertEquals("conteudo do jogo", Files.readString(destDir.resolve("bin/jogo.exe")));
    }

    @Test
    void rejectsEntryOutsideDestination() throws IOException {
        InputStream archive = createTarZst(Map.of("../fora.txt", "mau"));
        Path destDir = dir.resolve("jogo");

        assertThrows(IOException.class, () -> new ZSTDExtractor().extractFile(archive, destDir));
        assertFalse(Files.exists(dir.resolve("fora.txt")));
    }

    // Cria um .tar.zst em memória com as entradas dadas (nome -> texto)
    private static InputStream createTarZst(Map<String, String> files) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (TarArchiveOutputStream tar = new TarArchiveOutputStream(new ZstdOutputStream(bytes))) {
            for (Map.Entry<String, String> file : files.entrySet()) {
                byte[] content = file.getValue().getBytes(StandardCharsets.UTF_8);
                TarArchiveEntry entry = new TarArchiveEntry(file.getKey());
                entry.setSize(content.length); // o tar precisa do tamanho antes dos bytes
                tar.putArchiveEntry(entry);
                tar.write(content);
                tar.closeArchiveEntry();
            }
        }
        return new ByteArrayInputStream(bytes.toByteArray());
    }
}
