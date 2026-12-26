package controller;

import ui.utils.I18n;
import domain.Settings;
import store.Store;
import ui.LibraryUI;
import ui.SettingsDialog;
import ui.menu.MainMenuUI;

import java.io.IOException;

/** The settings window. */
public class SettingsController {

    private final LibraryUI view;
    private final Store<Settings> store;

    public SettingsController(MainMenuUI menu, Store<Settings> store) {
        this.view = menu.library();
        this.store = store;
        menu.onSettings(this::edit);
    }

    private void edit() {
        try {
            var changed = SettingsDialog.show(view.window(), store.load());
            if (changed.isPresent()) {
                store.save(changed.get());
            }
        } catch (IOException e) {
            view.showError(I18n.t("settings.failed", e.getMessage()));
        }
    }
}
