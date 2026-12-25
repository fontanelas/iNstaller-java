package store;

import domain.Settings;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Settings on disk. A saved drive that no longer exists is replaced by the default. */
public class SettingsStore implements Store<Settings> {

    private final Store<Settings> json;

    /** @param file JSON file with the settings */
    public SettingsStore(Path file) {
        this.json = new JsonStore<>(file, Settings.class, Settings::defaults);
    }

    /** settings.json in the local application data folder. */
    public static Path defaultFile() {
        return Path.of(System.getenv("LOCALAPPDATA"), "iNstaller", "settings.json");
    }

    @Override
    public Settings load() throws IOException {
        Settings saved = json.load();
        Settings defaults = Settings.defaults();
        // a saved drive may be gone (USB stick or external disk)
        return new Settings(
                existingOr(saved.installDrive(), defaults.installDrive()),
                existingOr(saved.downloadDrive(), defaults.downloadDrive()));
    }

    @Override
    public void save(Settings settings) throws IOException {
        json.save(settings);
    }

    private static Path existingOr(Path path, Path fallback) {
        return path != null && Files.isDirectory(path) ? path : fallback;
    }
}
