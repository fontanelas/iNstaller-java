package domain;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;

/**
 * A game that is installed on this computer.
 *
 * @param name    game name
 * @param steamId Steam application id
 * @param folder  installation folder
 * @param exePath executable, relative to folder
 * @param args    launch arguments
 * @param version version of the game, or null
 */
public record InstalledGame(String name, int steamId, Path folder, String exePath, List<String> args,
                            String version) {

    /** A game without a version. */
    public InstalledGame(String name, int steamId, Path folder, String exePath, List<String> args) {
        this(name, steamId, folder, exePath, args, null);
    }

    /**
     * Full path of the game executable. exePath comes from the pack, so it is
     * rejected if it points outside the game folder.
     */
    public Path executable() throws IOException {
        if (exePath == null || exePath.isBlank()) {
            throw new IOException("The pack has no executable path");
        }
        Path root = folder.toAbsolutePath().normalize();
        Path executable;
        try {
            executable = root.resolve(exePath).normalize();
        } catch (InvalidPathException e) {
            throw new IOException("Invalid executable path: " + exePath, e);
        }
        if (!executable.startsWith(root) || executable.equals(root)) {
            throw new IOException("Executable outside the game folder: " + exePath);
        }
        return executable;
    }
}
