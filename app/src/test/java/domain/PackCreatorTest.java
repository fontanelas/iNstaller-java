package domain;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import services.InstallService;
import store.JsonStore;

class PackCreatorTest {

    @TempDir
    Path dir;

    private Path game;
    private Path packs;
    private KeyPair keys;

    @BeforeEach
    void setUp() throws Exception {
        game = dir.resolve("game");
        packs = dir.resolve("packs");
        Files.createDirectories(game.resolve("bin"));
        Files.writeString(game.resolve("bin/portal2.exe"), "the game");
        keys = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
    }

    @Test
    void createdPackCanBeInstalled() throws Exception {
        PackCreator creator = creator(game.resolve("bin/portal2.exe"));

        Path pack = creator.createPack(packs, keys);

        try (Pack opened = Pack.open(pack)) {
            assertEquals("bin/portal2.exe", opened.metadata().exePath());
            assertArrayEquals(keys.getPublic().getEncoded(), opened.publicKey().getEncoded());
            assertTrue(opened.verifyContent(bytes -> { }));
        }

        InstallService service = new InstallService(
                new JsonStore<>(dir.resolve("library.json"), Library.class, () -> new Library(null)),
                new JsonStore<>(dir.resolve("trusted.json"), TrustedKeys.class, () -> new TrustedKeys(null)));
        InstalledGame installed = service.install(pack, dir.resolve("installed"), false, key -> true, bytes -> { });

        assertEquals("the game", Files.readString(installed.executable()));
        // no temporary files left next to the pack
        try (Stream<Path> files = Files.list(packs)) {
            assertEquals(List.of(pack), files.toList());
        }
    }

    @Test
    void rejectsExecutableOutsideGameFolder() throws IOException {
        Path outside = Files.writeString(dir.resolve("outside.exe"), "x");

        assertThrows(IOException.class, () -> creator(outside).createPack(packs, keys));
    }

    @Test
    void doesNotOverwriteAPack() throws Exception {
        PackCreator creator = creator(Path.of("bin/portal2.exe"));
        creator.createPack(packs, keys);

        assertThrows(IOException.class, () -> creator.createPack(packs, keys));
    }

    private PackCreator creator(Path exe) {
        return new PackCreator("Portal 2", game, exe, 620, List.of("-novid"));
    }
}
