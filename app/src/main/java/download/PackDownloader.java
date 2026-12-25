package download;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

import domain.Pack;

/** Downloads packs. Whoever receives the Pack is responsible for closing it. */
public interface PackDownloader {
    /** Downloads the pack described by a .torrent file and opens it. */
    Pack download(File torrentFile, Path destDir, DownloadProgress progress)
            throws IOException, InterruptedException;

    /** Downloads the pack of a magnet link and opens it. */
    Pack download(String magnet, Path destDir, DownloadProgress progress)
            throws IOException, InterruptedException;

    /** Same as the .torrent download, without progress. */
    default Pack download(File torrentFile, Path destDir) throws IOException, InterruptedException {
        return download(torrentFile, destDir, (done, total) -> { });
    }

    /** Same as the magnet download, without progress. */
    default Pack download(String magnet, Path destDir) throws IOException, InterruptedException {
        return download(magnet, destDir, (done, total) -> { });
    }
}
