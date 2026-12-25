package ui;

import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.util.Optional;

/** Asks for a magnet link or a .torrent file. */
public final class DownloadDialog {

    private DownloadDialog() {
    }

    /** A magnet link or the path of a .torrent file; empty if the user cancels. */
    public static Optional<String> show(Window owner) {
        FormDialog form = new FormDialog(owner, "Download");
        TextField source = form.addFile("Magnet or .torrent");

        while (form.confirm()) {
            if (!source.getText().isBlank()) {
                return Optional.of(source.getText().trim());
            }
            form.warn("Paste a magnet link or choose a file.");
        }
        return Optional.empty();
    }
}
