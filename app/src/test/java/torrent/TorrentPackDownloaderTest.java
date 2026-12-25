package torrent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.OutputStream;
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
import org.libtorrent4j.SessionManager;
import org.libtorrent4j.SessionParams;
import org.libtorrent4j.SettingsPack;
import org.libtorrent4j.TorrentBuilder;
import org.libtorrent4j.TorrentHandle;
import org.libtorrent4j.TorrentInfo;
import org.libtorrent4j.swig.create_torrent;
import org.libtorrent4j.swig.settings_pack;

import domain.Pack;
import utils.PackSignature;

// Everything runs on 127.0.0.1: nothing is downloaded from the internet
@Timeout(60)
class TorrentPackDownloaderTest {

    @TempDir
    Path dir;

    private final TorrentPackDownloader downloader =
            new TorrentPackDownloader(localSettings(), Duration.ofSeconds(10));

    @Test
    void rejectsMissingTorrentFile() {
        assertThrows(IOException.class,
                () -> downloader.download(dir.resolve("nao-existe.torrent").toFile(), dir));
    }

    @Test
    void rejectsInvalidTorrentFile() throws IOException {
        Path torrent = Files.writeString(dir.resolve("bad.torrent"), "this is not a torrent");

        assertThrows(IOException.class, () -> downloader.download(torrent.toFile(), dir));
    }

    @Test
    void rejectsInvalidMagnet() {
        assertThrows(IOException.class, () -> downloader.download("magnet:?dn=sem-hash", dir));
    }

    @Test
    void opensPackThatIsAlreadyDownloaded() throws Exception {
        Path destDir = Files.createDirectory(dir.resolve("downloads"));
        byte[] data = createTorrent(createPack(destDir));
        Path torrent = Files.write(dir.resolve("jogo.torrent"), data);

        try (Pack pack = downloader.download(torrent.toFile(), destDir)) {
            assertEquals("Portal 2", pack.metadata().name());
        }
    }

    @Test
    void downloadsFromMagnet() throws Exception {
        Path seedDir = Files.createDirectory(dir.resolve("seed"));
        Path original = createPack(seedDir);
        TorrentInfo info = new TorrentInfo(createTorrent(original));
        Path destDir = dir.resolve("downloads");

        SessionManager seeder = new SessionManager();
        seeder.start(new SessionParams(localSettings()));
        try {
            seeder.download(info, seedDir.toFile());
            waitUntilSeeding(seeder, info);
            String magnet = "magnet:?xt=urn:btih:" + info.infoHash().toHex()
                    + "&x.pe=127.0.0.1:" + seeder.swig().listen_port();

            long[] last = new long[2];
            try (Pack pack = downloader.download(magnet, destDir, (done, total) -> {
                last[0] = done;
                last[1] = total;
            })) {
                assertEquals("Portal 2", pack.metadata().name());
            }
            assertEquals(Files.size(original), last[0]);
            assertEquals(Files.size(original), last[1]);
        } finally {
            seeder.stop();
        }
        assertEquals(-1, Files.mismatch(original, destDir.resolve("jogo.pack")));
    }

    @Test
    void givesUpWhenDownloadStalls() {
        TorrentPackDownloader impatient =
                new TorrentPackDownloader(localSettings(), Duration.ofSeconds(1));
        String magnetWithoutPeers = "magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567";

        assertThrows(IOException.class, () -> impatient.download(magnetWithoutPeers, dir));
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

    private static byte[] createTorrent(Path file) throws IOException {
        return new TorrentBuilder()
                .path(file.toFile())
                .flags(create_torrent.v1_only)
                .generate()
                .entry()
                .bencode();
    }

    private static void waitUntilSeeding(SessionManager session, TorrentInfo info)
            throws InterruptedException {
        TorrentHandle handle = session.find(info.infoHash());
        while (handle == null || !handle.status().isSeeding()) {
            Thread.sleep(100);
            handle = session.find(info.infoHash());
        }
    }
}
