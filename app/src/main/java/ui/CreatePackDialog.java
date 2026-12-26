package ui;

import ui.utils.I18n;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Asks for everything needed to create a pack. */
public final class CreatePackDialog {

    /** steamId is 0 when the user leaves it empty. */
    public record Request(String name, Path gameDir, Path exePath, int steamId, List<String> args,
                          String version, Path outDir) {
    }

    private CreatePackDialog() {
    }

    /** Empty if the user cancels. */
    public static Optional<Request> show(Window owner) {
        FormDialog form = new FormDialog(owner, I18n.t("library.create"));
        TextField name = form.addText(I18n.t("form.name"), "");
        TextField gameDir = form.addFolder(I18n.t("form.gameFolder"));
        TextField exe = form.addFile(I18n.t("form.executable"));
        TextField version = form.addText(I18n.t("form.version"), "");
        version.setPromptText(I18n.t("form.optional"));
        TextField args = form.addText(I18n.t("form.args"), "");
        TextField steamId = form.addText(I18n.t("form.steamId"), "");
        steamId.setPromptText(I18n.t("form.steamHint"));
        TextField outDir = form.addFolder(I18n.t("form.saveIn"));

        while (form.confirm()) {
            if (name.getText().isBlank() || gameDir.getText().isBlank()
                    || exe.getText().isBlank() || outDir.getText().isBlank()) {
                form.warn(I18n.t("form.needFields"));
                continue;
            }
            int id = 0;
            String typed = steamId.getText().trim();
            if (!typed.isEmpty()) {
                // at most nine digits, so that it always fits in an int
                if (!typed.matches("\\d{1,9}")) {
                    form.warn(I18n.t("form.badSteamId"));
                    continue;
                }
                id = Integer.parseInt(typed);
            }
            String arguments = args.getText().trim();
            return Optional.of(new Request(
                    name.getText().trim(),
                    Path.of(gameDir.getText().trim()),
                    Path.of(exe.getText().trim()),
                    id,
                    arguments.isEmpty() ? List.of() : List.of(arguments.split("\\s+")),
                    version.getText().trim(),
                    Path.of(outDir.getText().trim())));
        }
        return Optional.empty();
    }
}
