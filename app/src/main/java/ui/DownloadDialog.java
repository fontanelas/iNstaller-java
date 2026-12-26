package ui;

import ui.utils.I18n;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.util.Optional;

/** Asks for a magnet link or a .torrent file. */
public final class DownloadDialog {

    private DownloadDialog() {
    }

    /** A magnet link or the path of a .torrent file; empty if the user cancels. */
    public static Optional<String> show(Window owner) {
        FormDialog form = new FormDialog(owner, I18n.t("library.download"));
        TextField source = form.addFile(I18n.t("download.source"));

        while (form.confirm()) {
            if (!source.getText().isBlank()) {
                return Optional.of(source.getText().trim());
            }
            form.warn(I18n.t("download.needSource"));
        }
        return Optional.empty();
    }
}
