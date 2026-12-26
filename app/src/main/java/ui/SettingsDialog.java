package ui;

import ui.manager.PreferencesManager;
import ui.utils.Theme;
import ui.utils.Animations;
import domain.Settings;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.stage.Window;
import services.CoverService;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

/** Lets the user choose the drives, the colour theme, the SteamGridDB key and what closing does. */
public final class SettingsDialog {

    private SettingsDialog() {
    }

    /**
     * The new drives; empty if the user cancels. Everything else is saved
     * here, so the caller only has to deal with the drives.
     */
    public static Optional<Settings> show(Window owner, Settings current) {
        FormDialog form = new FormDialog(owner, "Settings");
        ComboBox<Path> install = drives(current.installDrive());
        ComboBox<Path> downloads = drives(current.downloadDrive());
        form.add("Install games on", install);
        form.add("Download packs to", downloads);
        ComboBox<Theme> theme = new ComboBox<>();
        theme.getItems().setAll(Theme.values());
        theme.setValue(PreferencesManager.theme());
        form.add("Theme", theme);
        // hidden like a password, so it does not show up in screenshots
        PasswordField key = new PasswordField();
        key.setPromptText("Needed to download covers");
        key.setPrefColumnCount(24);
        form.add("SteamGridDB key", key);
        Path keyFile = CoverService.defaultKeyFile();
        String savedKey = "";
        try {
            savedKey = CoverService.readKey(keyFile);
        } catch (IOException e) {
            form.warn("Could not read the SteamGridDB key: " + e.getMessage());
        }
        key.setText(savedKey);
        CheckBox background = new CheckBox("Keep working in the background when closed");
        background.setSelected(PreferencesManager.keepInBackground());
        form.addFullRow(background);

        if (!form.confirm()) {
            return Optional.empty();
        }
        PreferencesManager.setKeepInBackground(background.isSelected());
        PreferencesManager.setTheme(theme.getValue());
        PreferencesManager.applyTheme(owner.getScene().getStylesheets());
        Animations.fadeIn(owner.getScene().getRoot(), 0);
        if (!key.getText().trim().equals(savedKey)) {
            try {
                CoverService.saveKey(keyFile, key.getText());
            } catch (IOException e) {
                form.warn("Could not save the SteamGridDB key: " + e.getMessage());
            }
        }
        return Optional.of(new Settings(install.getValue(), downloads.getValue()));
    }

    private static ComboBox<Path> drives(Path selected) {
        ComboBox<Path> box = new ComboBox<>();
        for (File root : File.listRoots()) {
            box.getItems().add(root.toPath());
        }
        box.setValue(selected);
        return box;
    }
}
