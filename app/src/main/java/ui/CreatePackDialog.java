package ui;

import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Asks for everything needed to create a pack. */
public final class CreatePackDialog {

    public record Request(String name, Path gameDir, Path exePath, int steamId, List<String> args, Path outDir) {
    }

    private CreatePackDialog() {
    }

    /** Empty if the user cancels. */
    public static Optional<Request> show(Window owner) {
        FormDialog form = new FormDialog(owner, "Create pack");
        TextField name = form.addText("Name", "");
        TextField gameDir = form.addFolder("Game folder");
        TextField exe = form.addFile("Executable");
        TextField steamId = form.addText("Steam ID", "0");
        TextField args = form.addText("Arguments", "");
        TextField outDir = form.addFolder("Save pack in");

        while (form.confirm()) {
            if (name.getText().isBlank() || gameDir.getText().isBlank()
                    || exe.getText().isBlank() || outDir.getText().isBlank()) {
                form.warn("Fill in the name, both folders and the executable.");
                continue;
            }
            if (!steamId.getText().trim().matches("\\d{1,9}")) {
                form.warn("The Steam ID must be a number.");
                continue;
            }
            String arguments = args.getText().trim();
            return Optional.of(new Request(
                    name.getText().trim(),
                    Path.of(gameDir.getText().trim()),
                    Path.of(exe.getText().trim()),
                    Integer.parseInt(steamId.getText().trim()),
                    arguments.isEmpty() ? List.of() : List.of(arguments.split("\\s+")),
                    Path.of(outDir.getText().trim())));
        }
        return Optional.empty();
    }
}
