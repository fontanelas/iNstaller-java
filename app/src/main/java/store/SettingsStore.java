package store;

import domain.Settings;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** JsonStore com a regra que só as definições têm: discos que já não existem. */
public class SettingsStore implements Store<Settings> {

    private final Store<Settings> json;

    public SettingsStore(Path file) {
        this.json = new JsonStore<>(file, Settings.class, Settings::defaults);
    }

    // %LOCALAPPDATA%\iNstaller\settings.json
    public static Path defaultFile() {
        return Path.of(System.getenv("LOCALAPPDATA"), "iNstaller", "settings.json");
    }

    @Override
    public Settings load() throws IOException {
        Settings saved = json.load();
        Settings defaults = Settings.defaults();
        // Um disco guardado pode já não existir (pen ou disco externo)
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
