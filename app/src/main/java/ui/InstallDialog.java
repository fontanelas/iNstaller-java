package ui;

import javafx.scene.control.CheckBox;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.nio.file.Path;
import java.util.Optional;

/** Asks which pack to install. */
public final class InstallDialog {

    public record Request(Path packFile, boolean skipHash) {
    }

    private InstallDialog() {
    }

    /** Empty if the user cancels. */
    public static Optional<Request> show(Window owner) {
        FormDialog form = new FormDialog(owner, "Install pack");
        TextField pack = form.addFile("Pack file");
        CheckBox skip = new CheckBox("Skip the integrity check (a changed game would not be detected)");
        form.addFullRow(skip);

        while (form.confirm()) {
            if (!pack.getText().isBlank()) {
                return Optional.of(new Request(Path.of(pack.getText().trim()), skip.isSelected()));
            }
            form.warn("Choose a pack file.");
        }
        return Optional.empty();
    }
}
