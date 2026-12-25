package ui;

import domain.Settings;
import javafx.scene.control.ComboBox;
import javafx.stage.Window;

import java.io.File;
import java.nio.file.Path;
import java.util.Optional;

/** Lets the user choose the drives. */
public final class SettingsDialog {

    private SettingsDialog() {
    }

    /** The new settings; empty if the user cancels. */
    public static Optional<Settings> show(Window owner, Settings current) {
        FormDialog form = new FormDialog(owner, "Settings");
        ComboBox<Path> install = drives(current.installDrive());
        ComboBox<Path> downloads = drives(current.downloadDrive());
        form.add("Install games on", install);
        form.add("Download packs to", downloads);

        if (!form.confirm()) {
            return Optional.empty();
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
