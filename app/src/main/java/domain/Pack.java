package domain;

import utils.JsonParser;
import utils.PackSignature;
import utils.Hash;

import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.io.InputStream;
import java.util.function.LongConsumer;

/**
 * An open .pack file: a zip with metadata.json, metadata.sig, pack.pub and game.content.
 * Close it after use.
 */
public class Pack implements AutoCloseable {

    private final ZipFile zip;
    private final GameMetadata metadata;
    private final ZipEntry content;
    private final PublicKey publicKey;
    private final Path file;

    private Pack(Path file, ZipFile zip, GameMetadata metadata, ZipEntry content, PublicKey publicKey) {
        this.file = file;
        this.zip = zip;
        this.metadata = metadata;
        this.content = content;
        this.publicKey = publicKey;
    }

    /**
     * Opens a pack and checks the signature of its metadata.
     * The content hash is not checked here, see verifyContent.
     *
     * @throws IOException if an entry is missing or the signature is not valid
     */
    public static Pack open(Path file) throws IOException {
        ZipFile zip = new ZipFile(file.toFile());

        try {
            ZipEntry content = requireEntry(zip, "game.content");

            byte[] json = readEntry(zip, "metadata.json");
            byte[] signature = readEntry(zip, "metadata.sig");
            byte[] keyBytes = readEntry(zip, "pack.pub");

            PublicKey pk = KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(keyBytes));

            if (!PackSignature.verify(json, signature, pk)){
                throw new IOException("Signature verification failed");
            }

            GameMetadata metadata = JsonParser.parseJson(new ByteArrayInputStream(json));

            return new Pack(file, zip, metadata, content, pk);

        }
        catch (RuntimeException | IOException e) {
            zip.close();
            throw e;
        }
        catch (GeneralSecurityException e) {
            zip.close();
            throw new IOException("Unable to verify the content", e);
        }
    }

    private static ZipEntry requireEntry(ZipFile zip, String name) throws IOException {
        ZipEntry entry = zip.getEntry(name);
        if (entry == null) {
            throw new IOException("Entry " + name + " not found");
        }
        return entry;
    }

    private static byte[] readEntry(ZipFile zip, String name) throws IOException {
        try (InputStream in = zip.getInputStream(requireEntry(zip, name))) {
            return in.readAllBytes();
        }
    }

    /** The .pack file that was opened. */
    public Path file() {
        return file;
    }

    /** Metadata of the game. */
    public GameMetadata metadata() {
        return metadata;
    }

    /** Key that signed the pack. Trusting it is up to whoever installs. */
    public PublicKey publicKey() {
        return publicKey;
    }

    /** Size in bytes of game.content, to turn progress into a percentage. */
    public long contentSize() {
        return content.getSize();
    }

    /**
     * Compares game.content with the signed hash. It reads the whole file, so it is
     * not part of open(): the caller decides whether to run it.
     *
     * @param onProgress receives the number of bytes read so far
     */
    public boolean verifyContent(LongConsumer onProgress) throws IOException {
        try (InputStream in = openContent()) {
            return Hash.check(metadata.hash(), in, onProgress);
        }
    }

    /** Opens the compressed game. The caller closes the stream. */
    public InputStream openContent() throws IOException {
        return zip.getInputStream(content);
    }

    @Override
    public void close() throws IOException {
        zip.close();
    }
}
