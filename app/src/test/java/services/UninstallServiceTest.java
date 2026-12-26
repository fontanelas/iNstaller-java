package services;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import domain.InstalledGame;
import domain.Library;
import store.JsonStore;
import store.Store;

class UninstallServiceTest {

    @TempDir
    Path dir;

    @Test
    void deletesTheFolderAndForgetsTheGame() throws IOException {
        Path folder = Files.createDirectories(dir.resolve("Portal 2").resolve("bin")).getParent();
        Files.writeString(folder.resolve("bin").resolve("portal2.exe"), "game");

        uninstall(folder);

        assertFalse(Files.exists(folder));
    }

    @Test
    void forgetsAGameWhoseFolderIsAlreadyGone() throws IOException {
        uninstall(dir.resolve("deleted by hand"));
    }

    private void uninstall(Path folder) throws IOException {
        Store<Library> store = new JsonStore<>(dir.resolve("library.json"),
                Library.class, () -> new Library(Map.of()));
        InstalledGame game = new InstalledGame("Portal 2", 620, folder, "bin/portal2.exe", List.of());
        Library library = store.load();
        library.add(game);
        store.save(library);
        assertTrue(store.load().find("Portal 2").isPresent());

        new UninstallService(store).uninstall(game);

        assertTrue(store.load().find("Portal 2").isEmpty());
    }
}
