package compression;

import com.github.luben.zstd.ZstdOutputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public class ZSTDCompressor implements Compressor {

    @Override
    public void compressFile(Path sourceDir, Path outFile) throws IOException {
        Path source = sourceDir.toAbsolutePath().normalize();
        Path out = outFile.toAbsolutePath().normalize();

        if (!Files.isDirectory(source)) {
            throw new IOException("A origem não é uma pasta: " + sourceDir);
        }
        if (out.startsWith(source)) {
            throw new IOException("O ficheiro de saída não pode estar dentro da origem: " + outFile);
        }

        try {
            writeTarZst(source, out);
        } catch (IOException | RuntimeException e) {
            // não deixar para trás um ficheiro a meio
            Files.deleteIfExists(out);
            throw e;
        }
    }

    private static void writeTarZst(Path source, Path out) throws IOException {
        try (TarArchiveOutputStream tar = new TarArchiveOutputStream(new ZstdOutputStream(Files.newOutputStream(out)));
             Stream<Path> paths = Files.walk(source)) {

            tar.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX);
            tar.setBigNumberMode(TarArchiveOutputStream.BIGNUMBER_POSIX);

            // as pastas também são entradas, senão as vazias perdiam-se
            for (Path path : paths.filter(p -> !p.equals(source)).toList()) {
                String name = source.relativize(path).toString().replace('\\', '/');
                tar.putArchiveEntry(new TarArchiveEntry(path.toFile(), name));
                if (Files.isRegularFile(path)) {
                    Files.copy(path, tar);
                }
                tar.closeArchiveEntry();
            }
        }
    }
}
