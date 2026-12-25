package services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import compression.ZSTDCompressor;
import domain.InstalledGame;
import domain.Library;
import domain.TrustedKeys;
import store.JsonStore;
import store.Store;
import utils.Hash;
import utils.PackSignature;

class InstallServiceTest {

    @TempDir
    Path dir;

    private Store<Library> store;
    private InstallService service;
    private Path games;
    private Store<TrustedKeys> trust;
    private String exePath = "bin/portal2.exe";

    @BeforeEach
    void setUp() {
        store = new JsonStore<>(dir.resolve("library.json"), Library.class, () -> new Library(null));
        trust = new JsonStore<>(dir.resolve("trusted.json"), TrustedKeys.class, () -> new TrustedKeys(null));
        service = new InstallService(store, trust);
        games = dir.resolve("games");
    }

    @Test
    void installsAndRegistersGame() throws Exception {
        Path pack = createPack(content("ola"), null);
        Path target = games.resolve("Portal 2");

        InstalledGame game = service.install(pack, target, false, key -> true, bytes -> { });

        assertEquals("ola", Files.readString(target.resolve("bin/portal2.exe")));
        assertEquals(game, store.load().find("Portal 2").orElseThrow());
        assertEquals(List.of("Portal 2"), names(games));
    }

    @Test
    void wrongHashInstallsNothing() throws Exception {
        Path pack = createPack(content("ola"), "0".repeat(64));
        Path target = games.resolve("Portal 2");

        assertThrows(IOException.class, () -> service.install(pack, target, false, key -> true, bytes -> { }));

        assertFalse(Files.exists(target));
        assertTrue(store.load().games().isEmpty());
    }

    @Test
    void skipHashInstallsAnyway() throws Exception {
        Path pack = createPack(content("ola"), "0".repeat(64));
        Path target = games.resolve("Portal 2");

        service.install(pack, target, true, key -> true, bytes -> { });

        assertTrue(Files.exists(target.resolve("bin/portal2.exe")));
    }

    @Test
    void failedExtractionLeavesNoFolders() throws Exception {
        Path pack = createPack("not a zstd file".getBytes(StandardCharsets.UTF_8), null);
        Path target = games.resolve("Portal 2");

        assertThrows(IOException.class, () -> service.install(pack, target, false, key -> true, bytes -> { }));

        assertEquals(List.of(), names(games));
    }

    @Test
    void refusedKeyInstallsNothing() throws Exception {
        Path pack = createPack(content("ola"), null);
        Path target = games.resolve("Portal 2");

        assertThrows(IOException.class,
                () -> service.install(pack, target, false, key -> false, bytes -> { }));

        assertFalse(Files.exists(target));
        assertTrue(trust.load().fingerprints().isEmpty());
    }

    @Test
    void asksOnlyOncePerKey() throws Exception {
        Path pack = createPack(content("ola"), null);
        service.install(pack, games.resolve("Portal 2"), false, key -> true, bytes -> { });
        store.save(new Library(null));

        // the same key again: askTrust would refuse, so it must not be called
        service.install(pack, games.resolve("copy"), false, key -> false, bytes -> { });

        assertTrue(Files.exists(games.resolve("copy")));
    }

    @Test
    void rejectsExecutableOutsideGameFolder() throws Exception {
        for (String bad : List.of("../outside.exe", "bin/../../outside.exe",
                "C:/Windows/System32/cmd.exe", "/Windows/notepad.exe", "", ".")) {
            exePath = bad;
            Path pack = createPack(content("ola"), null);
            Path target = games.resolve("Portal 2");

            assertThrows(IOException.class,
                    () -> service.install(pack, target, false, key -> true, bytes -> { }), bad);
            assertFalse(Files.exists(target), bad);
        }
    }

    private byte[] content(String exe) throws IOException {
        Path source = dir.resolve("source");
        Files.createDirectories(source.resolve("bin"));
        Files.writeString(source.resolve("bin/portal2.exe"), exe);
        Path archive = dir.resolve("game.content");
        new ZSTDCompressor().compressFile(source, archive);
        return Files.readAllBytes(archive);
    }

    // hash == null means the real hash of the content
    private Path createPack(byte[] content, String hash) throws Exception {
        if (hash == null) {
            hash = Hash.sha256(new java.io.ByteArrayInputStream(content));
        }
        byte[] metadata = """
                {"name": "Portal 2", "steamId": 620, "hash": "%s",
                 "exePath": "%s", "args": [], "compression": "ZSTD"}
                """.formatted(hash, exePath).getBytes(StandardCharsets.UTF_8);
        KeyPair keys = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();

        Path file = dir.resolve("game.pack");
        try (OutputStream out = Files.newOutputStream(file);
             ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("metadata.json"));
            zip.write(metadata);
            zip.putNextEntry(new ZipEntry("metadata.sig"));
            zip.write(PackSignature.sign(metadata, keys.getPrivate()));
            zip.putNextEntry(new ZipEntry("pack.pub"));
            zip.write(keys.getPublic().getEncoded());
            zip.putNextEntry(new ZipEntry("game.content"));
            zip.write(content);
        }
        return file;
    }

    private static List<String> names(Path folder) throws IOException {
        try (Stream<Path> children = Files.list(folder)) {
            return children.map(p -> p.getFileName().toString()).toList();
        }
    }
}
