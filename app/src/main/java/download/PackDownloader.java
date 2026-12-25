package download;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

import domain.Pack;

// Whoever receives the Pack is responsible for closing it
public interface PackDownloader {
    Pack download(File torrentFile, Path destDir, DownloadProgress progress)
            throws IOException, InterruptedException;

    Pack download(String magnet, Path destDir, DownloadProgress progress)
            throws IOException, InterruptedException;

    default Pack download(File torrentFile, Path destDir) throws IOException, InterruptedException {
        return download(torrentFile, destDir, (done, total) -> { });
    }

    default Pack download(String magnet, Path destDir) throws IOException, InterruptedException {
        return download(magnet, destDir, (done, total) -> { });
    }
}
