package domain;

import utils.JsonParser;

import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.nio.file.Path;
import java.io.File;
import java.io.InputStream;

public class Pack implements AutoCloseable {

    private final ZipFile zip;
    private final GameMetadata metadata;
    private final ZipEntry content;

    private Pack(ZipFile zip, GameMetadata metadata, ZipEntry content) {
        this.zip = zip;
        this.metadata = metadata;
        this.content = content;
    }

    public static Pack open(Path file) throws IOException {
        ZipFile zip = new ZipFile(file.toFile());
        try {
            ZipEntry json = requireEntry(zip, "metadata.json");
            ZipEntry content = requireEntry(zip, "game.content");

            GameMetadata metadata;
            try (InputStream in = zip.getInputStream(json)) {
                metadata = JsonParser.parseJson(in);
            }
            return new Pack(zip, metadata, content);

        }
        catch (RuntimeException | IOException e) {
            zip.close();
            throw e;
        }
    }

    private static ZipEntry requireEntry(ZipFile zip, String name) throws IOException {
        ZipEntry entry = zip.getEntry(name);
        if (entry == null) {
            throw new IOException("Entry " + name + " not found");
        }
        return entry;
    }

    public GameMetadata metadata() {
        return metadata;
    }

    public InputStream openContent() throws IOException {
        return zip.getInputStream(content);
    }

    @Override
    public void close() throws IOException {
        zip.close();
    }
}
