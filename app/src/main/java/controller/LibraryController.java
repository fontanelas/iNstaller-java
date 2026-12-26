package controller;

import domain.InstalledGame;
import domain.Library;
import services.CoverService;
import services.UninstallService;
import store.Store;
import ui.EditGameDialog;
import ui.LibraryUI;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** The games on the home screen: show them, play, edit or uninstall one. */
public class LibraryController {

    private final LibraryUI view;
    private final Store<Library> libraryStore;
    private final UninstallService uninstallService;

    public LibraryController(LibraryUI view, Store<Library> libraryStore, UninstallService uninstallService) {
        this.view = view;
        this.libraryStore = libraryStore;
        this.uninstallService = uninstallService;
        view.onPlay(this::play);
        view.onEdit(this::edit);
        view.onUninstall(this::uninstall);
    }

    /** Called when the program starts, and whenever the library changes. */
    public void showLibrary() {
        try {
            List<InstalledGame> games = new ArrayList<>(libraryStore.load().games().values());
            view.showGames(games);
            Tasks.inBackground("covers", () -> showCovers(games));
        } catch (IOException | RuntimeException e) {
            // not a dialog: this also runs before the window exists
            view.showNotice("Could not read the library: " + Tasks.describe(e));
        }
    }

    private void showCovers(List<InstalledGame> games) {
        try {
            CoverService covers = new CoverService(CoverService.defaultCacheFolder(),
                    CoverService.readKey(CoverService.defaultKeyFile()));
            for (InstalledGame game : games) {
                covers.cover(game.steamId(), game.name())
                        .ifPresent(file -> view.showCover(game.name(), file));
                covers.hero(game.steamId(), game.name())
                        .ifPresent(file -> view.showHero(game.name(), file));
            }
        } catch (IOException | RuntimeException e) {
            view.showNotice("Could not get the covers: " + Tasks.describe(e));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void play() {
        view.selectedGame().ifPresent(game -> {
            try {
                Path executable = game.executable();
                if (!Files.isRegularFile(executable)) {
                    throw new IOException("The game executable is missing: " + executable);
                }
                List<String> command = new ArrayList<>();
                command.add(executable.toString());
                if (game.args() != null) {
                    command.addAll(game.args());
                }
                new ProcessBuilder(command)
                        // games expect to start in the folder of their executable
                        .directory(executable.getParent().toFile())
                        // output nobody reads would fill a buffer and freeze the game
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                        .start();
                view.showNotice("Started " + game.name() + ".");
            } catch (IOException | RuntimeException e) {
                view.showError("Could not start " + game.name() + ": " + Tasks.describe(e));
            }
        });
    }

    // only the library entry changes: the folder and the pack stay as they are
    private void edit() {
        view.selectedGame().ifPresent(game ->
                EditGameDialog.show(view.window(), game).ifPresent(edited -> {
                    try {
                        Library library = libraryStore.load();
                        library.update(game.name(), edited);
                        libraryStore.save(library);
                        view.forgetCover(game.name());
                        showLibrary();
                        view.selectGame(edited.name());
                        view.showNotice(edited.name() + " was saved.");
                    } catch (IOException | RuntimeException e) {
                        view.showError("Could not save " + game.name() + ": " + Tasks.describe(e));
                    }
                }));
    }

    private void uninstall() {
        view.selectedGame().ifPresent(game -> {
            Path folder = game.folder().toAbsolutePath().normalize();
            // the folder comes from a file on disk, and everything in it is deleted
            if (folder.getParent() == null || !folder.getParent().endsWith(Path.of("iNstaller", "games"))) {
                view.showError("Refusing to delete a folder that is not inside iNstaller\\games:\n" + folder);
                return;
            }
            if (!view.confirm("Uninstall " + game.name() + "?\n\nThis deletes " + folder
                    + " and everything in it, saves included if the game keeps them there.")) {
                return;
            }
            view.showBusy("Uninstalling " + game.name() + "...");
            Tasks.inBackground("uninstall", () -> {
                try {
                    uninstallService.uninstall(game);
                    view.showReady(game.name() + " was uninstalled.");
                } catch (IOException | RuntimeException e) {
                    view.showReady("Uninstall failed.");
                    view.showError("Could not uninstall " + game.name() + ": " + Tasks.describe(e)
                            + "\nClose the game and try again.");
                }
                showLibrary();
            });
        });
    }
}
