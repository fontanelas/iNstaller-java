package compression;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import com.github.luben.zstd.ZstdInputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;

/**
 * Extracts a tar archive compressed with Zstandard.
 * Entries that would be written outside the destination are rejected.
 */
public class ZSTDExtractor implements Extractor {
    @Override
    public void extractFile(InputStream inputStream, Path destDir) throws IOException {
        try (ZstdInputStream zstdInputStream = new ZstdInputStream(inputStream)) {
            TarArchiveInputStream tarInputStream = new TarArchiveInputStream(zstdInputStream);
            TarArchiveEntry entry;
            while ((entry = tarInputStream.getNextEntry()) != null) {

                Path root = destDir.toAbsolutePath().normalize();
                Path target = root.resolve(entry.getName()).normalize();

                if (!target.startsWith(root)) {
                    throw new IOException("Entry outside the destination folder: " + entry.getName());
                }

                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(tarInputStream, target);
                }

            }

            tarInputStream.close();
        }
    }
}
