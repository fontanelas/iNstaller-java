package torrent;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;

import org.libtorrent4j.AddTorrentParams;
import org.libtorrent4j.AnnounceEntry;
import org.libtorrent4j.SessionManager;
import org.libtorrent4j.SessionParams;
import org.libtorrent4j.SettingsPack;
import org.libtorrent4j.Sha1Hash;
import org.libtorrent4j.TorrentHandle;
import org.libtorrent4j.TorrentInfo;
import org.libtorrent4j.TorrentStatus;
import org.libtorrent4j.swig.libtorrent;
import org.libtorrent4j.swig.string_vector;
import org.libtorrent4j.swig.torrent_flags_t;

import domain.Pack;
import download.DownloadProgress;
import download.PackDownloader;

/**
 * Downloads packs through BitTorrent. The torrent must contain a single .pack file.
 * A download with no progress for too long fails.
 */
public class TorrentPackDownloader implements PackDownloader {

    private static final Duration DEFAULT_STALL_TIMEOUT = Duration.ofMinutes(2);
    private static final long POLL_MILLIS = 200;

    private final SettingsPack settings;
    private final Duration stallTimeout;

    /** Downloader with the default settings and a two minute stall timeout. */
    public TorrentPackDownloader() {
        this(new SettingsPack(), DEFAULT_STALL_TIMEOUT);
    }

    // For tests: local network only and short timeouts
    TorrentPackDownloader(SettingsPack settings, Duration stallTimeout) {
        this.settings = settings;
        this.stallTimeout = stallTimeout;
    }

    @Override
    public Pack download(File torrentFile, Path destDir, DownloadProgress progress)
            throws IOException, InterruptedException {
        Objects.requireNonNull(torrentFile, "torrentFile");
        Objects.requireNonNull(destDir, "destDir");
        if (!torrentFile.isFile()) {
            throw new IOException(".torrent file not found: " + torrentFile);
        }

        TorrentInfo info;
        try {
            info = new TorrentInfo(torrentFile);
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid .torrent file: " + torrentFile, e);
        }

        return download(info.infoHash(), destDir, progress, session -> {
            session.download(info, destDir.toFile());
            addTrackers(session, info.infoHash(), torrentFile);
        });
    }

    @Override
    public Pack download(String magnet, Path destDir, DownloadProgress progress)
            throws IOException, InterruptedException {
        Objects.requireNonNull(magnet, "magnet");
        Objects.requireNonNull(destDir, "destDir");

        Sha1Hash hash;
        try {
            hash = AddTorrentParams.parseMagnetUri(magnet).getInfoHashes().getBest();
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid magnet: " + magnet, e);
        }

        // The session asks peers for the metadata and goes straight on to the download
        return download(hash, destDir, progress,
                session -> session.download(magnet, destDir.toFile(), new torrent_flags_t()));
    }

    private Pack download(Sha1Hash hash, Path destDir, DownloadProgress progress, Starter starter)
            throws IOException, InterruptedException {
        Files.createDirectories(destDir);

        Path pack;
        SessionManager session = new SessionManager();
        session.start(new SessionParams(settings));
        try {
            starter.start(session);
            pack = destDir.resolve(waitUntilFinished(session, hash, progress));
        } finally {
            session.stop();
        }
        // Only after the session stops is the file fully on disk and released
        return Pack.open(pack);
    }

    // Returns the name of the downloaded file
    private String waitUntilFinished(SessionManager session, Sha1Hash hash, DownloadProgress progress)
            throws IOException, InterruptedException {
        long lastDone = 0;
        long lastProgress = System.nanoTime();

        while (true) {
            TorrentHandle handle = session.find(hash);
            if (handle != null && handle.isValid()) {
                TorrentStatus status = handle.status();
                if (status.errorCode().isError()) {
                    throw new IOException("Download error: " + status.errorCode().getMessage());
                }
                progress.network(status.numPeers(), status.downloadPayloadRate());
                // the total is 0 until a magnet has received its metadata
                if (status.totalWanted() > 0) {
                    progress.update(status.totalWantedDone(), status.totalWanted());
                }
                if (status.isFinished()) {
                    TorrentInfo info = handle.torrentFile();
                    if (info.numFiles() != 1) {
                        throw new IOException("The torrent must contain a single .pack file");
                    }
                    return info.name();
                }
                if (status.totalDone() > lastDone) {
                    lastDone = status.totalDone();
                    lastProgress = System.nanoTime();
                }
            }
            if (System.nanoTime() - lastProgress > stallTimeout.toNanos()) {
                throw new IOException("Download stalled for " + stallTimeout.toSeconds() + " seconds");
            }
            Thread.sleep(POLL_MILLIS);
        }
    }

    // Adding a torrent this way ignores the trackers written in the file, and a
    // private torrent has no other way of finding peers
    private static void addTrackers(SessionManager session, Sha1Hash hash, File torrentFile)
            throws IOException, InterruptedException {
        string_vector trackers = libtorrent.load_torrent_file(torrentFile.getAbsolutePath()).getTrackers();
        TorrentHandle handle = session.find(hash);
        // the torrent is added in the background
        for (int i = 0; handle == null && i < 50; i++) {
            Thread.sleep(POLL_MILLIS / 4);
            handle = session.find(hash);
        }
        if (handle == null) {
            throw new IOException("The torrent could not be added");
        }
        for (int i = 0; i < trackers.size(); i++) {
            handle.addTracker(new AnnounceEntry(trackers.get(i)));
        }
    }

    private interface Starter {
        void start(SessionManager session) throws IOException, InterruptedException;
    }
}
