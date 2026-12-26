package ui;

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
        FormDialog form = new FormDialog(owner, "Edit game");
        Path folder = game.folder().toAbsolutePath().normalize();

        TextField name = form.addText("Name", game.name());
        TextField steamId = form.addText("Steam ID", game.steamId() > 0 ? String.valueOf(game.steamId()) : "");
        steamId.setPromptText("Optional: finds the right cover");
        TextField exe = form.addFile("Executable");
        exe.setText(game.exePath() == null ? "" : folder.resolve(game.exePath()).normalize().toString());
        TextField version = form.addText("Game version", game.version() == null ? "" : game.version());
        TextField args = form.addText("Arguments",
                game.args() == null ? "" : String.join(" ", game.args()));

        while (form.confirm()) {
            String typedId = steamId.getText().trim();
            if (name.getText().isBlank() || exe.getText().isBlank()) {
                form.warn("Fill in the name and the executable.");
                continue;
            }
            // at most nine digits, so that it always fits in an int
            if (!typedId.isEmpty() && !typedId.matches("\\d{1,9}")) {
                form.warn("The Steam ID is a number, such as 367520. Leave it empty if you do not know it.");
                continue;
            }
            Path executable = folder.resolve(exe.getText().trim()).normalize();
            if (!executable.startsWith(folder) || !executable.toFile().isFile()) {
                form.warn("The executable must be a file inside the folder of the game:\n" + folder);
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
