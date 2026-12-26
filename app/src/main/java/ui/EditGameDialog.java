package ui;

import ui.utils.I18n;
import domain.InstalledGame;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Changes what the library knows about an installed game. */
public final class EditGameDialog {

    private EditGameDialog() {
    }

    /** The game as edited, in the same folder; empty if the user cancels. */
    public static Optional<InstalledGame> show(Window owner, InstalledGame game) {
        FormDialog form = new FormDialog(owner, I18n.t("dialog.edit"));
        Path folder = game.folder().toAbsolutePath().normalize();

        TextField name = form.addText(I18n.t("form.name"), game.name());
        TextField steamId = form.addText(I18n.t("form.steamId"), game.steamId() > 0 ? String.valueOf(game.steamId()) : "");
        steamId.setPromptText(I18n.t("form.steamHint"));
        TextField exe = form.addFile(I18n.t("form.executable"));
        exe.setText(game.exePath() == null ? "" : folder.resolve(game.exePath()).normalize().toString());
        TextField version = form.addText(I18n.t("form.version"), game.version() == null ? "" : game.version());
        TextField args = form.addText(I18n.t("form.args"),
                game.args() == null ? "" : String.join(" ", game.args()));

        while (form.confirm()) {
            String typedId = steamId.getText().trim();
            if (name.getText().isBlank() || exe.getText().isBlank()) {
                form.warn(I18n.t("form.needNameExe"));
                continue;
            }
            // at most nine digits, so that it always fits in an int
            if (!typedId.isEmpty() && !typedId.matches("\\d{1,9}")) {
                form.warn(I18n.t("form.badSteamId"));
                continue;
            }
            Path executable = folder.resolve(exe.getText().trim()).normalize();
            if (!executable.startsWith(folder) || !executable.toFile().isFile()) {
                form.warn(I18n.t("form.badExe") + "\n" + folder);
                continue;
            }
            String arguments = args.getText().trim();
            return Optional.of(new InstalledGame(
                    name.getText().trim(),
                    typedId.isEmpty() ? 0 : Integer.parseInt(typedId),
                    game.folder(),
                    folder.relativize(executable).toString().replace('\\', '/'),
                    // untouched arguments are kept as they are, spaces inside one included
                    game.args() != null && arguments.equals(String.join(" ", game.args()))
                            ? game.args()
                            : arguments.isEmpty() ? List.of() : List.of(arguments.split("\\s+")),
                    version.getText().isBlank() ? null : version.getText().trim()));
        }
        return Optional.empty();
    }
}
