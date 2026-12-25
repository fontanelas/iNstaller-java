package domain;

import compression.ZSTDCompressor;
import utils.PackSignature;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.List;

/**
 * Creates packs. Not implemented yet.
 *
 * @param gameDir folder with the game
 * @param exePath executable of the game
 * @param steamId Steam application id
 * @param args    launch arguments
 */
public record PackCreator(Path gameDir, Path exePath, int steamId, List<String> args) {

    public void createPack(String gameName, Path outDir) throws IOException {

        Path tempDir = Settings.defaults().tempDir().resolve(gameName);
        Path content = Files.createFile(tempDir.resolve("game.content"));
        ZSTDCompressor compressor = new ZSTDCompressor();
        compressor.compressFile(gameDir, content);

        try {
            PackSignature.sign(content.toBytes);
        } catch (GeneralSecurityException e) {
            throw new RuntimeException("Failed to sign game.", e);

        }

        Path metadata = tempDir.resolve("game.metadata");
        Path metadata

        //compresses gameDir into ZSTD only for now
        //signs ZSTD
        //makes metadata.json
        //didn't put private and public keys for now, just thinking how ts going to workout
        // for compression it will work like the extractor, an interface and then ZSTD extractor
        //writes it all down into a .

    }
}
