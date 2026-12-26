package ui;

import javafx.scene.control.DialogPane;
import ui.utils.I18n;
import ui.utils.AppInfo;
import ui.utils.WindowFrame;
import ui.manager.AudioManager;
import ui.manager.PreferencesManager;
import ui.utils.Sound;
import ui.utils.Animations;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;

/** Rows of "label, field, optional browse button" with OK and Cancel. */
class FormDialog {

    private final Dialog<ButtonType> dialog = new Dialog<>();
    private final GridPane form = new GridPane();
    private final Window owner;
    private int row;
    private boolean animated;

    FormDialog(Window owner, String title) {
        this.owner = owner;
        form.setHgap(10);
        form.setVgap(10);
        dialog.initOwner(owner);
        WindowFrame.decorate(dialog, title);
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        PreferencesManager.applyTheme(dialog.getDialogPane().getStylesheets());
        translateButtons(dialog.getDialogPane());
    }

    // OK and Cancel would otherwise follow the system, not the chosen language
    static void translateButtons(DialogPane pane) {
        if (pane.lookupButton(ButtonType.OK) instanceof Button ok) {
            ok.setText(I18n.t("ok"));
        }
        if (pane.lookupButton(ButtonType.CANCEL) instanceof Button cancel) {
            cancel.setText(I18n.t("cancel"));
        }
    }

    TextField addText(String label, String value) {
        TextField field = new TextField(value);
        field.setPrefColumnCount(28);
        add(label, field, null);
        return field;
    }

    TextField addFile(String label) {
        TextField field = new TextField();
        field.setPrefColumnCount(28);
        add(label, field, browse(field, false));
        return field;
    }

    TextField addFolder(String label) {
        TextField field = new TextField();
        field.setPrefColumnCount(28);
        add(label, field, browse(field, true));
        return field;
    }

    void add(String label, Node field) {
        add(label, field, null);
    }

    void addFullRow(Node node) {
        form.add(node, 1, row++, 2, 1);
    }

    /** Shows the form; true if OK was chosen. */
    boolean confirm() {
        if (!animated) {
            animated = true;
            Animations.animateButtons(dialog.getDialogPane());
        }
        return dialog.showAndWait().filter(ButtonType.OK::equals).isPresent();
    }

    void warn(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message);
        alert.initOwner(owner);
        translateButtons(alert.getDialogPane());
        WindowFrame.decorate(alert, AppInfo.NAME);
        PreferencesManager.applyTheme(alert.getDialogPane().getStylesheets());
        AudioManager.play(Sound.WARNING);
        alert.showAndWait();
    }

    private void add(String label, Node field, Node button) {
        form.add(new Label(label), 0, row);
        form.add(field, 1, row);
        if (button != null) {
            form.add(button, 2, row);
        }
        row++;
    }

    private Button browse(TextField field, boolean folder) {
        Button button = new Button(I18n.t("browse"));
        button.setOnAction(e -> {
            File chosen = folder
                    ? new DirectoryChooser().showDialog(owner)
                    : new FileChooser().showOpenDialog(owner);
            if (chosen != null) {
                field.setText(chosen.getAbsolutePath());
            }
        });
        return button;
    }
}
