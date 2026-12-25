package services;

import compression.ZSTDExtractor;
import domain.GameMetadata;
import domain.InstalledGame;
import domain.Library;
import domain.Pack;
import domain.TrustedKeys;
import store.Store;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.PublicKey;
import java.util.Comparator;
import java.util.List;
import java.util.function.LongConsumer;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Installs packs and records them in the library. */
public class InstallService {

    private final Store<Library> libraryStore;

    private final Store<TrustedKeys> trustStore;

    /**
     * @param libraryStore where the library is kept
     * @param trustStore   where the accepted keys are kept
     */
    public InstallService(Store<Library> libraryStore, Store<TrustedKeys> trustStore) {
        this.libraryStore = libraryStore;
        this.trustStore = trustStore;
    }

    /**
     * Installs a pack into outDir and registers the game in the library.
     * Nothing is left in outDir if the installation fails.
     *
     * @param askTrust       called only for a key that is not trusted yet; true accepts and remembers it
     * @param onHashProgress receives the number of bytes hashed; unused when skipHash is true
     */
    public InstalledGame install(Path packFile, Path outDir, boolean skipHash,
            Predicate<PublicKey> askTrust, LongConsumer onHashProgress) throws IOException {
        Path target = outDir.toAbsolutePath().normalize();
        if (Files.exists(target)) {
            throw new IOException("Folder " + target + " already exists");
        }

        try (Pack pack = Pack.open(packFile)) {
            GameMetadata metadata = pack.metadata();
            Library library = libraryStore.load();

            // checked before the slow part
            if (library.find(metadata.name()).isPresent()) {
                throw new IOException(metadata.name() + " is already installed");
            }
            if (!"ZSTD".equalsIgnoreCase(metadata.compression())) {
                throw new IOException("Unsupported compression: " + metadata.compression());
            }
            // rejects a bad exePath before anything is written
            InstalledGame game = new InstalledGame(metadata.name(), metadata.steamId(), target,
                    metadata.exePath(), metadata.args());
            game.executable();

            requireTrust(pack.publicKey(), askTrust);

            if (!skipHash && !pack.verifyContent(onHashProgress)) {
                throw new IOException("Hash check failed");
            }

            extract(pack, target);

            library.add(game);
            libraryStore.save(library);
            return game;
        }
    }

    private void requireTrust(PublicKey key, Predicate<PublicKey> askTrust) throws IOException {
        TrustedKeys trusted = trustStore.load();
        if (trusted.trusts(key)) {
            return;
        }
        if (!askTrust.test(key)) {
            throw new IOException("The pack was signed with a key you do not trust");
        }
        trusted.trust(key);
        trustStore.save(trusted);
    }

    // Extracts next to the target (same drive, so the final move is just a rename)
    private static void extract(Pack pack, Path target) throws IOException {
        Files.createDirectories(target.getParent());
        Path temporary = Files.createTempDirectory(target.getParent(), ".installing-");
        try {
            try (InputStream in = pack.openContent()) {
                new ZSTDExtractor().extractFile(in, temporary);
            }
            Files.move(temporary, target);
        } catch (IOException | RuntimeException e) {
            deleteRecursively(temporary);
            throw e;
        }
    }

    private static void deleteRecursively(Path folder) throws IOException {
        List<Path> paths;
        try (Stream<Path> walk = Files.walk(folder)) {
            // children before their parents
            paths = walk.sorted(Comparator.reverseOrder()).toList();
        }
        for (Path path : paths) {
            Files.delete(path);
        }
    }
}
