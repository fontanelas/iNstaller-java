package controller;

import domain.PackCreator;
import ui.CreatePackDialog;
import ui.LibraryUI;
import utils.KeyStorage;

import java.io.IOException;
import java.nio.file.Path;
import java.security.GeneralSecurityException;

/** Turning a game folder into a signed pack. */
public class CreatePackController {

    private final LibraryUI view;

    public CreatePackController(LibraryUI view) {
        this.view = view;
        view.onCreatePack(this::createPack);
    }

    private void createPack() {
        CreatePackDialog.show(view.window()).ifPresent(request -> {
            view.showBusy("Creating the pack of " + request.name() + ". Large games take a while...");
            Tasks.inBackground("create-pack", () -> {
                try {
                    Path pack = new PackCreator(request.name(), request.gameDir(), request.exePath(),
                            request.steamId(), request.args(), request.version())
                            .createPack(request.outDir(), KeyStorage.loadOrCreate(KeyStorage.defaultFolder()));
                    view.showReady("Pack created: " + pack);
                } catch (IOException | GeneralSecurityException | RuntimeException e) {
                    view.showReady("Could not create the pack.");
                    view.showError("Could not create the pack: " + Tasks.describe(e));
                }
            });
        });
    }
}
