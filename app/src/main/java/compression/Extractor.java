package compression;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

/** Unpacks a compressed archive into a folder. */
interface Extractor {
    /**
     * Extracts an archive into destDir.
     *
     * @param in      compressed archive
     * @param destDir folder that receives the files
     * @throws IOException if reading fails or an entry points outside destDir
     */
    void extractFile(InputStream in, Path destDir) throws IOException;
}
