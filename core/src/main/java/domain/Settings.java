package domain;

import java.nio.file.Path;

public record Settings(Path installDrive, Path downloadDrive) {

    private static final String ROOT = "iNstaller";

    // Por omissão, o disco onde está a pasta do utilizador (normalmente C:\)
    public static Settings defaults() {
        Path drive = Path.of(System.getProperty("user.home")).getRoot();
        return new Settings(drive, drive);
    }

    public Path gamesDir()     { return installDrive.resolve(ROOT).resolve("games"); }
    public Path tempDir()      { return installDrive.resolve(ROOT).resolve("temp"); }
    public Path downloadsDir() { return downloadDrive.resolve(ROOT).resolve("downloads"); }

    // O nome vem do JSON do pack, por isso tem de ser uma única pasta dentro de gamesDir
    public Path gameDir(String gameName) {
        if (gameName == null || gameName.isBlank()
                || gameName.matches(".*[<>:\"/\\\\|?*].*")
                || gameName.endsWith(".") || gameName.endsWith(" ")) {
            throw new IllegalArgumentException("Nome de jogo inválido: " + gameName);
        }
        return gamesDir().resolve(gameName);
    }
}
