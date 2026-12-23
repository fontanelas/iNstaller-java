package download;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

import domain.Pack;

// Quem recebe o Pack é responsável por o fechar
public interface PackDownloader {
    Pack download(File torrentFile, Path destDir) throws IOException, InterruptedException;
    Pack download(String magnet, Path destDir) throws IOException, InterruptedException;
}
