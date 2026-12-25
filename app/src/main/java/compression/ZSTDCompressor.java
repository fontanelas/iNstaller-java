package compression;

import com.github.luben.zstd.ZstdOutputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * Writes a tar archive compressed with Zstandard, including empty folders.
 * No partial file is left behind if it fails.
 */
public class ZSTDCompressor implements Compressor {

    @Override
    public void compressFile(Path sourceDir, Path outFile) throws IOException {
        Path source = sourceDir.toAbsolutePath().normalize();
        Path out = outFile.toAbsolutePath().normalize();

        if (!Files.isDirectory(source)) {
            throw new IOException("The source is not a folder: " + sourceDir);
        }
        if (out.startsWith(source)) {
            throw new IOException("The output file cannot be inside the source folder: " + outFile);
        }

        try {
            writeTarZst(source, out);
        } catch (IOException | RuntimeException e) {
            // do not leave a half-written file behind
            Files.deleteIfExists(out);
            throw e;
        }
    }

    private static void writeTarZst(Path source, Path out) throws IOException {
        try (TarArchiveOutputStream tar = new TarArchiveOutputStream(new ZstdOutputStream(Files.newOutputStream(out)));
             Stream<Path> paths = Files.walk(source)) {

            tar.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX);
            tar.setBigNumberMode(TarArchiveOutputStream.BIGNUMBER_POSIX);

            // folders are entries too, otherwise empty ones would be lost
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
