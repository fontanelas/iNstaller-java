package domain;

import java.nio.file.Path;

/**
 * Drives chosen by the user.
 *
 * @param installDrive  drive where games are installed
 * @param downloadDrive drive where packs are downloaded
 */
public record Settings(Path installDrive, Path downloadDrive) {

    private static final String ROOT = "iNstaller";

    /** Uses the drive of the user folder for both. */
    public static Settings defaults() {
        Path drive = Path.of(System.getProperty("user.home")).getRoot();
        return new Settings(drive, drive);
    }

    /** Folder with the installed games. */
    public Path gamesDir()     { return installDrive.resolve(ROOT).resolve("games"); }
    /** Folder for temporary files. */
    public Path tempDir()      { return installDrive.resolve(ROOT).resolve("temp"); }
    /** Folder for downloaded packs. */
    public Path downloadsDir() { return downloadDrive.resolve(ROOT).resolve("downloads"); }

    /**
     * Folder of a game. The name comes from a pack, so it must be a single folder name.
     *
     * @throws IllegalArgumentException if the name is not a valid folder name
     */
    public Path gameDir(String gameName) {
        if (gameName == null || gameName.isBlank()
                || gameName.matches(".*[<>:\"/\\\\|?*].*")
                || gameName.endsWith(".") || gameName.endsWith(" ")) {
            throw new IllegalArgumentException("Invalid game name: " + gameName);
        }
        return gamesDir().resolve(gameName);
    }
}
