package controller;

import ui.utils.I18n;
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
            view.showBusy(I18n.t("create.busy", request.name()));
            Tasks.inBackground("create-pack", () -> {
                try {
                    Path pack = new PackCreator(request.name(), request.gameDir(), request.exePath(),
                            request.steamId(), request.args(), request.version())
                            .createPack(request.outDir(), KeyStorage.loadOrCreate(KeyStorage.defaultFolder()));
                    view.showReady(I18n.t("create.done", pack));
                } catch (IOException | GeneralSecurityException | RuntimeException e) {
                    view.showReady(I18n.t("create.failed"));
                    view.showError(I18n.t("create.error", Tasks.describe(e)));
                }
            });
        });
    }
}
