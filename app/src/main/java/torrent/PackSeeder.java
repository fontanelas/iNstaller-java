package torrent;

import domain.Pack;
import org.libtorrent4j.SessionManager;
import org.libtorrent4j.SessionParams;
import org.libtorrent4j.SettingsPack;
import org.libtorrent4j.Sha1Hash;
import org.libtorrent4j.TorrentBuilder;
import org.libtorrent4j.TorrentHandle;
import org.libtorrent4j.TorrentInfo;
import org.libtorrent4j.TorrentStatus;
import org.libtorrent4j.swig.create_torrent;

import java.io.IOException;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shares packs with other people: it is the tracker and the seeder. The torrents are
 * private, so peers are only found through this tracker (no DHT). Sharing lasts
 * while this object is open.
 */
public class PackSeeder implements AutoCloseable {

    private static final int TRACKER_PORT = 6969;
    private static final int TORRENT_PORT = 6881;
    private static final long WAIT_MILLIS = 50;

    /** A pack being shared and how it is going. */
    public record Shared(String id, String name, Path torrentFile, int peers, long uploadBytesPerSecond) {
    }

    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final SessionManager session = new SessionManager();
    private final Tracker tracker;
    private final String host;

    private record Entry(Sha1Hash hash, String name, Path torrentFile) {
    }

    /**
     * @param host    address the others use to reach this computer
     * @param keyFile keeps the tracker key, so old .torrent files stay valid
     */
    public PackSeeder(String host, Path keyFile) throws IOException {
        this(host, loadKey(keyFile), TRACKER_PORT,
                new SettingsPack().listenInterfaces("0.0.0.0:" + TORRENT_PORT));
    }

    // For tests: any free port on this computer only
    PackSeeder(String host, String key, int trackerPort, SettingsPack settings) throws IOException {
        this.host = host;
        this.tracker = new Tracker(key, trackerPort);
        session.start(new SessionParams(settings));
    }

    /** tracker.key in the local application data folder. */
    public static Path defaultKeyFile() {
        return Path.of(System.getenv("LOCALAPPDATA"), "iNstaller", "tracker.key");
    }

    /** Address of this computer on the local network; no data is sent to find it. */
    public static String localAddress() {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.connect(InetAddress.getByName("203.0.113.1"), 9);
            return socket.getLocalAddress().getHostAddress();
        } catch (IOException e) {
            return "127.0.0.1";
        }
    }

    /**
     * Starts sharing a pack and writes the .torrent file next to it, which is what
     * the others need to download it.
     *
     * @throws IOException if the file is not a valid pack or cannot be shared
     */
    public Shared share(Path packFile) throws IOException, InterruptedException {
        Path pack = packFile.toAbsolutePath();
        try (Pack ignored = Pack.open(pack)) {
            // only signed packs are shared
        }

        byte[] data = new TorrentBuilder()
                .path(pack.toFile())
                .flags(create_torrent.v1_only)
                .setPrivate(true)
                .addTracker(tracker.announceUrl(host))
                .generate()
                .entry()
                .bencode();
        TorrentInfo info = new TorrentInfo(data);
        String id = info.infoHash().toHex();
        Path torrentFile = pack.resolveSibling(pack.getFileName() + ".torrent");
        Files.write(torrentFile, data);

        // hashing above can take minutes, so only this part locks the list
        synchronized (this) {
            if (!entries.containsKey(id)) {
                tracker.allow(id, new InetSocketAddress(host, session.swig().listen_port()));
                session.download(info, pack.getParent().toFile());
                waitUntilAdded(info.infoHash());
                entries.put(id, new Entry(info.infoHash(), pack.getFileName().toString(), torrentFile));
            }
            return describe(id, entries.get(id));
        }
    }

    /** Stops sharing; the pack stays on disk. */
    public synchronized void stop(String id) {
        Entry entry = entries.remove(id);
        if (entry != null) {
            tracker.forbid(id);
            TorrentHandle handle = session.find(entry.hash());
            if (handle != null) {
                session.remove(handle);
            }
        }
    }

    /** What is being shared now. */
    public synchronized List<Shared> shared() {
        List<Shared> list = new ArrayList<>();
        entries.forEach((id, entry) -> list.add(describe(id, entry)));
        return list;
    }

    @Override
    public synchronized void close() {
        entries.clear();
        tracker.close();
        session.stop();
    }

    private Shared describe(String id, Entry entry) {
        TorrentHandle handle = session.find(entry.hash());
        TorrentStatus status = handle != null && handle.isValid() ? handle.status() : null;
        return new Shared(id, entry.name(), entry.torrentFile(),
                status == null ? 0 : status.numPeers(),
                status == null ? 0 : status.uploadPayloadRate());
    }

    // download() is asynchronous; wait so that stop() and status() find the torrent
    private void waitUntilAdded(Sha1Hash hash) throws InterruptedException, IOException {
        for (int i = 0; i < 100; i++) {
            if (session.find(hash) != null) {
                return;
            }
            Thread.sleep(WAIT_MILLIS);
        }
        throw new IOException("The torrent could not be added");
    }

    private static String loadKey(Path file) throws IOException {
        if (Files.exists(file)) {
            return Files.readString(file, StandardCharsets.US_ASCII).trim();
        }
        byte[] random = new byte[16];
        new SecureRandom().nextBytes(random);
        String key = HexFormat.of().formatHex(random);
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.writeString(file, key, StandardCharsets.US_ASCII);
        return key;
    }
}
