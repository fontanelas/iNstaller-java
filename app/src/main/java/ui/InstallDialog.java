package ui;

import ui.utils.I18n;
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
        FormDialog form = new FormDialog(owner, I18n.t("library.install"));
        TextField pack = form.addFile(I18n.t("form.packFile"));
        CheckBox skip = new CheckBox(I18n.t("form.skipCheck"));
        form.addFullRow(skip);

        while (form.confirm()) {
            if (!pack.getText().isBlank()) {
                return Optional.of(new Request(Path.of(pack.getText().trim()), skip.isSelected()));
            }
            form.warn(I18n.t("form.needPack"));
        }
        return Optional.empty();
    }
}
