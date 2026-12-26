package torrent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Duration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.libtorrent4j.SettingsPack;
import org.libtorrent4j.swig.settings_pack;

import domain.Pack;
import utils.PackSignature;

// Everything runs on 127.0.0.1: nothing is shared with the internet
@Timeout(90)
class PackSeederTest {

    @TempDir
    Path dir;

    @Test
    void anotherClientDownloadsThroughOurTracker() throws Exception {
        Path original = createPack(Files.createDirectory(dir.resolve("seed")));
        Path destDir = dir.resolve("downloads");

        try (PackSeeder seeder = new PackSeeder("127.0.0.1", "secret", 0, localSettings())) {
            PackSeeder.Shared shared = seeder.share(original);
            String torrent = Files.readString(shared.torrentFile(), StandardCharsets.ISO_8859_1);
            assertTrue(torrent.contains("7:privatei1e"));

            // the .torrent has no peers: they can only come from the tracker
            TorrentPackDownloader downloader =
                    new TorrentPackDownloader(localSettings(), Duration.ofSeconds(30));
            try (Pack pack = downloader.download(shared.torrentFile().toFile(), destDir)) {
                assertEquals("Portal 2", pack.metadata().name());
            }

            assertEquals(1, seeder.shared().size());
            seeder.stop(shared.id());
            assertTrue(seeder.shared().isEmpty());
        }
        assertEquals(-1, Files.mismatch(original, destDir.resolve("jogo.pack")));
    }

    @Test
    void refusesFilesThatAreNotPacks() throws Exception {
        Path file = Files.writeString(dir.resolve("notes.pack"), "not a pack");

        try (PackSeeder seeder = new PackSeeder("127.0.0.1", "secret", 0, localSettings())) {
            assertThrows(IOException.class, () -> seeder.share(file));
        }
    }

    @Test
    void trackerRefusesStrangers() throws Exception {
        try (Tracker tracker = new Tracker("secret", 0);
             HttpClient http = HttpClient.newHttpClient()) {
            String url = tracker.announceUrl("127.0.0.1");
            String query = "?info_hash=aaaaaaaaaaaaaaaaaaaa&peer_id=bbbbbbbbbbbbbbbbbbbb&port=1000";

            assertTrue(get(http, url.replace("secret", "guess") + query).contains("Not allowed"));
            assertTrue(get(http, url + query).contains("Unknown torrent"));
            assertTrue(get(http, url).contains("Bad request"));
        }
    }

    private static String get(HttpClient http, String url) throws IOException, InterruptedException {
        return http.send(HttpRequest.newBuilder(URI.create(url)).build(),
                HttpResponse.BodyHandlers.ofString()).body();
    }

    private static SettingsPack localSettings() {
        SettingsPack settings = new SettingsPack().listenInterfaces("127.0.0.1:0");
        for (var option : new settings_pack.bool_types[] {
                settings_pack.bool_types.enable_dht,
                settings_pack.bool_types.enable_lsd,
                settings_pack.bool_types.enable_upnp,
                settings_pack.bool_types.enable_natpmp }) {
            settings.setBoolean(option.swigValue(), false);
        }
        return settings;
    }

    // Signed pack; the hash is the SHA-256 of "conteudo"
    private static Path createPack(Path folder) throws IOException, GeneralSecurityException {
        byte[] metadata = """
                {"name": "Portal 2", "steamId": 620,
                 "hash": "92359bb294288000958de4f1f20d5778681b14bfe2f0868104f79230942a6984",
                 "exePath": "bin/portal2.exe", "args": [], "compression": "ZSTD"}
                """.getBytes(StandardCharsets.UTF_8);
        KeyPair keys = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();

        Path file = folder.resolve("jogo.pack");
        try (OutputStream out = Files.newOutputStream(file);
             ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("metadata.json"));
            zip.write(metadata);
            zip.putNextEntry(new ZipEntry("metadata.sig"));
            zip.write(PackSignature.sign(metadata, keys.getPrivate()));
            zip.putNextEntry(new ZipEntry("pack.pub"));
            zip.write(keys.getPublic().getEncoded());
            zip.putNextEntry(new ZipEntry("game.content"));
            zip.write("conteudo".getBytes(StandardCharsets.UTF_8));
        }
        return file;
    }
}
