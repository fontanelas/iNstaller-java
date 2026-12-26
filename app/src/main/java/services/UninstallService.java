package services;

import domain.InstalledGame;
import domain.Library;
import utils.Delete;
import store.Store;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Uninstalls games: deletes their files and takes them out of the library. */
public class UninstallService {

    private final Store<Library> libraryStore;

    /**
     * @param libraryStore where the library is kept
     */
    public UninstallService(Store<Library> libraryStore) {
        this.libraryStore = libraryStore;
    }

    /**
     * Deletes the folder of the game, with everything in it, and removes the game
     * from the library. This cannot be undone.
     *
     * @param installedGame game to uninstall
     * @throws IOException              if a file cannot be deleted or the library cannot be saved;
     *                                  the game stays in the library if the deletion fails
     * @throws IllegalArgumentException if the game is not in the library
     */
    public void uninstall(InstalledGame installedGame) throws IOException {
        Path gamePath = installedGame.folder();
        // the user may have deleted the folder by hand; the library is still updated
        if (Files.exists(gamePath)) {
            Delete.deleteRecursively(gamePath);
        }

        Library temp = libraryStore.load();
        temp.remove(installedGame.name());
        libraryStore.save(temp);
    }
}
