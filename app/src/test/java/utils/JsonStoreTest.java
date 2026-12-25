package utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import domain.InstalledGame;
import domain.Library;
import domain.Settings;
import store.JsonStore;
import store.SettingsStore;
import store.Store;

class JsonStoreTest {

    @TempDir
    Path dir;

    @Test
    void returnsDefaultsWhenFileDoesNotExist() throws IOException {
        Store<Settings> store = new SettingsStore(dir.resolve("settings.json"));

        assertEquals(Settings.defaults(), store.load());
    }

    @Test
    void loadsWhatWasSaved() throws IOException {
        Store<Settings> store = new SettingsStore(dir.resolve("sub/settings.json"));
        Path install = Files.createDirectory(dir.resolve("install"));
        Path download = Files.createDirectory(dir.resolve("download"));

        store.save(new Settings(install, download));

        assertEquals(new Settings(install, download), store.load());
    }

    @Test
    void replacesMissingDriveWithDefault() throws IOException {
        Store<Settings> store = new SettingsStore(dir.resolve("settings.json"));

        store.save(new Settings(dir.resolve("nao-existe"), dir));

        assertEquals(new Settings(Settings.defaults().installDrive(), dir), store.load());
    }

    @Test
    void savesAndLoadsLibrary() throws IOException {
        Store<Library> store = new JsonStore<>(dir.resolve("library.json"), Library.class,
                () -> new Library(Map.of()));
        InstalledGame game = new InstalledGame("Portal 2", 620, dir.resolve("Portal 2"),
                "bin/portal2.exe", List.of("-novid"));
        Library library = new Library(Map.of(game.name(), game));

        store.save(library);

        assertEquals(library, store.load());
    }
}
