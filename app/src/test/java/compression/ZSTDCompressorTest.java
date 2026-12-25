package compression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ZSTDCompressorTest {

    @TempDir
    Path dir;

    @Test
    void compressedFolderExtractsTheSame() throws IOException {
        Path source = dir.resolve("origem");
        // nome com mais de 100 caracteres, para exercitar o LONGFILE_POSIX
        String longName = "pasta/" + "a".repeat(120) + ".txt";
        write(source.resolve("leiame.txt"), "ola");
        write(source.resolve("bin/jogo.exe"), "conteudo do jogo");
        write(source.resolve(longName), "nome comprido");
        Files.createDirectories(source.resolve("saves/vazia"));
        Path archive = dir.resolve("game.content");

        new ZSTDCompressor().compressFile(source, archive);

        Path dest = dir.resolve("destino");
        try (InputStream in = Files.newInputStream(archive)) {
            new ZSTDExtractor().extractFile(in, dest);
        }
        assertEquals("ola", Files.readString(dest.resolve("leiame.txt")));
        assertEquals("conteudo do jogo", Files.readString(dest.resolve("bin/jogo.exe")));
        assertEquals("nome comprido", Files.readString(dest.resolve(longName)));
        assertTrue(Files.isDirectory(dest.resolve("saves/vazia")));
    }

    @Test
    void rejectsOutputInsideSource() throws IOException {
        Path source = dir.resolve("origem");
        write(source.resolve("leiame.txt"), "ola");
        Path archive = source.resolve("game.content");

        assertThrows(IOException.class, () -> new ZSTDCompressor().compressFile(source, archive));
        assertFalse(Files.exists(archive));
    }

    @Test
    void rejectsMissingSource() {
        Path archive = dir.resolve("game.content");

        assertThrows(IOException.class,
                () -> new ZSTDCompressor().compressFile(dir.resolve("nao-existe"), archive));
        assertFalse(Files.exists(archive));
    }

    private static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }
}
