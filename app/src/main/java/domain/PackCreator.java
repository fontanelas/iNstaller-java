package domain;

import compression.ZSTDCompressor;
import tools.jackson.databind.ObjectMapper;
import utils.Hash;
import utils.PackSignature;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.util.List;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Creates the .pack file of a game.
 *
 * @param name    game name, also used as the file name
 * @param gameDir folder with the game
 * @param exePath executable of the game, inside gameDir (absolute or relative to it)
 * @param steamId Steam application id
 * @param args    launch arguments
 * @param version version of the game, or null
 */
public record PackCreator(String name, Path gameDir, Path exePath, int steamId, List<String> args,
                          String version) {

    /** A game without a version. */
    public PackCreator(String name, Path gameDir, Path exePath, int steamId, List<String> args) {
        this(name, gameDir, exePath, steamId, args, null);
    }

    /**
     * Writes outDir/name.pack, signed with the given keys.
     *
     * @return the new pack
     * @throws IOException if the input is not valid, the pack already exists or writing fails
     */
    public Path createPack(Path outDir, KeyPair keys) throws IOException, GeneralSecurityException {
        Path root = gameDir.toAbsolutePath().normalize();
        Path executable = root.resolve(exePath).normalize();
        if (!executable.startsWith(root) || !Files.isRegularFile(executable)) {
            throw new IOException("The executable must be a file inside the game folder: " + exePath);
        }
        try {
            // same rule the installer applies to the folder name
            Settings.defaults().gameDir(name);
        } catch (IllegalArgumentException e) {
            throw new IOException(e.getMessage(), e);
        }

        Path out = outDir.toAbsolutePath().normalize();
        if (out.startsWith(root)) {
            throw new IOException("The pack cannot be created inside the game folder");
        }
        Path pack = out.resolve(name + ".pack");
        if (Files.exists(pack)) {
            throw new IOException("Pack already exists: " + pack);
        }
        Files.createDirectories(out);

        // temporary file on the same drive as the pack
        Path content = Files.createTempFile(out, ".creating-", ".content");
        try {
            new ZSTDCompressor().compressFile(root, content);

            String hash;
            try (InputStream in = Files.newInputStream(content)) {
                hash = Hash.sha256(in);
            }

            GameMetadata metadata = new GameMetadata(name, steamId, hash,
                    root.relativize(executable).toString().replace('\\', '/'), args, "ZSTD",
                    version == null || version.isBlank() ? null : version.trim());
            byte[] json = new ObjectMapper().writeValueAsBytes(metadata);
            byte[] signature = PackSignature.sign(json, keys.getPrivate());

            writeZip(pack, json, signature, keys.getPublic().getEncoded(), content);
            return pack;
        } finally {
            Files.deleteIfExists(content);
        }
    }

    private static void writeZip(Path pack, byte[] json, byte[] signature, byte[] publicKey, Path content)
            throws IOException {
        OutputStream file = Files.newOutputStream(pack, StandardOpenOption.CREATE_NEW);
        try (ZipOutputStream zip = new ZipOutputStream(file)) {
            // the content is already compressed
            zip.setLevel(Deflater.NO_COMPRESSION);

            write(zip, "metadata.json", json);
            write(zip, "metadata.sig", signature);
            write(zip, "pack.pub", publicKey);

            zip.putNextEntry(new ZipEntry("game.content"));
            Files.copy(content, zip);
            zip.closeEntry();
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(pack);
            throw e;
        }
    }

    private static void write(ZipOutputStream zip, String name, byte[] data) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(data);
        zip.closeEntry();
    }
}
