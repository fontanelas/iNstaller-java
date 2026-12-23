package torrent;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;

import org.libtorrent4j.AddTorrentParams;
import org.libtorrent4j.SessionManager;
import org.libtorrent4j.SessionParams;
import org.libtorrent4j.SettingsPack;
import org.libtorrent4j.Sha1Hash;
import org.libtorrent4j.TorrentHandle;
import org.libtorrent4j.TorrentInfo;
import org.libtorrent4j.TorrentStatus;
import org.libtorrent4j.swig.torrent_flags_t;

import domain.Pack;
import download.PackDownloader;

public class TorrentPackDownloader implements PackDownloader {

    private static final Duration DEFAULT_STALL_TIMEOUT = Duration.ofMinutes(2);
    private static final long POLL_MILLIS = 200;

    private final SettingsPack settings;
    private final Duration stallTimeout;

    public TorrentPackDownloader() {
        this(new SettingsPack(), DEFAULT_STALL_TIMEOUT);
    }

    // Para os testes: rede só local e tempos curtos
    TorrentPackDownloader(SettingsPack settings, Duration stallTimeout) {
        this.settings = settings;
        this.stallTimeout = stallTimeout;
    }

    @Override
    public Pack download(File torrentFile, Path destDir) throws IOException, InterruptedException {
        Objects.requireNonNull(torrentFile, "torrentFile");
        Objects.requireNonNull(destDir, "destDir");
        if (!torrentFile.isFile()) {
            throw new IOException("Ficheiro .torrent não encontrado: " + torrentFile);
        }

        TorrentInfo info;
        try {
            info = new TorrentInfo(torrentFile);
        } catch (IllegalArgumentException e) {
            throw new IOException("Ficheiro .torrent inválido: " + torrentFile, e);
        }

        return download(info.infoHash(), destDir,
                session -> session.download(info, destDir.toFile()));
    }

    @Override
    public Pack download(String magnet, Path destDir) throws IOException, InterruptedException {
        Objects.requireNonNull(magnet, "magnet");
        Objects.requireNonNull(destDir, "destDir");

        Sha1Hash hash;
        try {
            hash = AddTorrentParams.parseMagnetUri(magnet).getInfoHashes().getBest();
        } catch (IllegalArgumentException e) {
            throw new IOException("Magnet inválido: " + magnet, e);
        }

        // A sessão pede os metadados aos peers e continua logo para o download
        return download(hash, destDir,
                session -> session.download(magnet, destDir.toFile(), new torrent_flags_t()));
    }

    private Pack download(Sha1Hash hash, Path destDir, Starter starter)
            throws IOException, InterruptedException {
        Files.createDirectories(destDir);

        Path pack;
        SessionManager session = new SessionManager();
        session.start(new SessionParams(settings));
        try {
            starter.start(session);
            pack = destDir.resolve(waitUntilFinished(session, hash));
        } finally {
            session.stop();
        }
        // Só depois de parar a sessão é que o ficheiro está todo no disco e livre
        return Pack.open(pack);
    }

    // Devolve o nome do ficheiro descarregado
    private String waitUntilFinished(SessionManager session, Sha1Hash hash)
            throws IOException, InterruptedException {
        long lastDone = 0;
        long lastProgress = System.nanoTime();

        while (true) {
            TorrentHandle handle = session.find(hash);
            if (handle != null && handle.isValid()) {
                TorrentStatus status = handle.status();
                if (status.errorCode().isError()) {
                    throw new IOException("Erro no download: " + status.errorCode().getMessage());
                }
                if (status.isFinished()) {
                    TorrentInfo info = handle.torrentFile();
                    if (info.numFiles() != 1) {
                        throw new IOException("O torrent tem de conter um único ficheiro .pack");
                    }
                    return info.name();
                }
                if (status.totalDone() > lastDone) {
                    lastDone = status.totalDone();
                    lastProgress = System.nanoTime();
                }
            }
            if (System.nanoTime() - lastProgress > stallTimeout.toNanos()) {
                throw new IOException("Download parado há " + stallTimeout.toSeconds() + " segundos");
            }
            Thread.sleep(POLL_MILLIS);
        }
    }

    private interface Starter {
        void start(SessionManager session);
    }
}
