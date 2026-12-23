package utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import domain.Settings;

class SettingsStoreTest {

    @TempDir
    Path dir;

    @Test
    void returnsDefaultsWhenFileDoesNotExist() {
        SettingsStore store = new SettingsStore(dir.resolve("settings.json"));

        assertEquals(Settings.defaults(), store.load());
    }

    @Test
    void loadsWhatWasSaved() throws IOException {
        SettingsStore store = new SettingsStore(dir.resolve("sub/settings.json"));
        Path install = Files.createDirectory(dir.resolve("install"));
        Path download = Files.createDirectory(dir.resolve("download"));

        store.save(new Settings(install, download));

        assertEquals(new Settings(install, download), store.load());
    }

    @Test
    void replacesMissingDriveWithDefault() throws IOException {
        SettingsStore store = new SettingsStore(dir.resolve("settings.json"));

        store.save(new Settings(dir.resolve("nao-existe"), dir));

        assertEquals(new Settings(Settings.defaults().installDrive(), dir), store.load());
    }
}
