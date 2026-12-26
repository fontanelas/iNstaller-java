package ui;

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
        FormDialog form = new FormDialog(owner, "Create pack");
        TextField name = form.addText("Name", "");
        TextField gameDir = form.addFolder("Game folder");
        TextField exe = form.addFile("Executable");
        TextField version = form.addText("Game version", "");
        version.setPromptText("Optional");
        TextField args = form.addText("Arguments", "");
        TextField steamId = form.addText("Steam ID", "");
        steamId.setPromptText("Optional: finds the right cover");
        TextField outDir = form.addFolder("Save pack in");

        while (form.confirm()) {
            if (name.getText().isBlank() || gameDir.getText().isBlank()
                    || exe.getText().isBlank() || outDir.getText().isBlank()) {
                form.warn("Fill in the name, both folders and the executable.");
                continue;
            }
            int id = 0;
            String typed = steamId.getText().trim();
            if (!typed.isEmpty()) {
                // at most nine digits, so that it always fits in an int
                if (!typed.matches("\\d{1,9}")) {
                    form.warn("The Steam ID is a number, such as 367520. Leave it empty if you do not know it.");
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
