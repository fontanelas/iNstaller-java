package compression;

import java.io.IOException;
import java.nio.file.Path;

interface Compressor {
    void compressFile(Path sourceDir, Path outFile) throws IOException;
}
