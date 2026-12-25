package compression;

import java.io.IOException;
import java.nio.file.Path;

/** Packs a game folder into a single compressed archive. */
interface Compressor {
    /**
     * Compresses everything inside sourceDir into outFile.
     *
     * @param sourceDir folder to compress
     * @param outFile   archive to create; must be outside sourceDir
     * @throws IOException if the source is not a folder or writing fails
     */
    void compressFile(Path sourceDir, Path outFile) throws IOException;
}
