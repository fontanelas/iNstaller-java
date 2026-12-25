package utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import domain.Settings;
import tools.jackson.databind.ObjectMapper;

public class SettingsStore {

    private final Path file;
    private final ObjectMapper mapper = new ObjectMapper();

    public SettingsStore(Path file) {
        this.file = file;
    }

    // %LOCALAPPDATA%\iNstaller\settings.json
    public static Path defaultFile() {
        return Path.of(System.getenv("LOCALAPPDATA"), "iNstaller", "settings.json");
    }

    public Settings load() {
        Settings defaults = Settings.defaults();
        if (Files.notExists(file)) {
            return defaults;
        }
        Settings saved = mapper.readValue(file.toFile(), Settings.class);
        // Um disco guardado pode já não existir (pen ou disco externo)
        return new Settings(
                existingOr(saved.installDrive(), defaults.installDrive()),
                existingOr(saved.downloadDrive(), defaults.downloadDrive()));
    }

    public void save(Settings settings) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        mapper.writeValue(file.toFile(), settings);
    }

    private static Path existingOr(Path path, Path fallback) {
        return path != null && Files.isDirectory(path) ? path : fallback;
    }
}
