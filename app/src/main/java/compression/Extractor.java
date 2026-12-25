package compression;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

interface Extractor {
    void extractFile(InputStream in, Path destDir) throws IOException;
}
