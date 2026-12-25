package domain;

import java.io.IOException;
import java.nio.file.Path;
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

    public void createPack(Path outDir) throws IOException {
        //compresses gameDir into ZSTD only for now
        //signs ZSTD
        //makes metadata.json
        //didn't put private and public keys for now, just thinking how ts going to workout
        // for compression it will work like the extractor, an interface and then ZSTD extractor
        //writes it all down into a file

    }
}
