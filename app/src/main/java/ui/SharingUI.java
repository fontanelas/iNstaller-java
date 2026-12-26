package ui;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import torrent.PackSeeder;
import ui.utils.Animations;
import ui.utils.Icons;
import ui.utils.UiThread;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * Code behind sharing.fxml: the packs this computer is sharing. It only shows things
 * and reports clicks. The show methods can be called from any thread.
 */
public class SharingUI {

    @FXML private Button menuButton;
    @FXML private Button shareButton;
    @FXML private TextField address;
    @FXML private ListView<PackSeeder.Shared> list;
    @FXML private Label status;

    private Consumer<String> stopAction = id -> {
    };

    @FXML
    private void initialize() {
        list.setCellFactory(view -> new Row());
        list.setPlaceholder(new Label("Nothing shared yet. Choose a pack to share it."));
        address.setText(PackSeeder.localAddress());
        menuButton.setGraphic(Icons.of(Icons.MENU));
        shareButton.setGraphic(Icons.of(Icons.SHARE));
        Animations.animateButton(menuButton);
        Animations.animateButton(shareButton);
    }

    public void onMenu(Runnable action) {
        menuButton.setOnAction(e -> action.run());
    }

    /** Called with the pack the user chose to share. */
    public void onShare(Consumer<Path> action) {
        shareButton.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Packs", "*.pack"));
            File file = chooser.showOpenDialog(shareButton.getScene().getWindow());
            if (file != null) {
                action.accept(file.toPath());
            }
        });
    }

    /** Called with the id of the pack to stop sharing. */
    public void onStop(Consumer<String> action) {
        stopAction = action;
    }

    /** Address the others use to reach this computer. */
    public String address() {
        return address.getText().trim();
    }

    public void showShared(List<PackSeeder.Shared> shared) {
        UiThread.run(() -> {
            if (!list.getItems().equals(shared)) {
                list.getItems().setAll(shared);
            }
            // the tracker starts with the first pack, with the address of that moment
            address.setDisable(!shared.isEmpty());
        });
    }

    public void showStatus(String message) {
        UiThread.run(() -> status.setText(message));
    }

    private class Row extends ListCell<PackSeeder.Shared> {

        @Override
        protected void updateItem(PackSeeder.Shared shared, boolean empty) {
            super.updateItem(shared, empty);
            if (empty || shared == null) {
                setGraphic(null);
                return;
            }
            Label name = new Label(shared.name());
            name.getStyleClass().add("row-name");
            Label activity = new Label(shared.peers() + " connected, sending "
                    + shared.uploadBytesPerSecond() / 1024 + " KB/s");
            activity.getStyleClass().add("muted");
            Region gap = new Region();
            HBox.setHgrow(gap, Priority.ALWAYS);

            Button copy = new Button("Copy .torrent path", Icons.of(Icons.COPY));
            copy.setOnAction(e -> {
                ClipboardContent content = new ClipboardContent();
                content.putString(shared.torrentFile().toString());
                Clipboard.getSystemClipboard().setContent(content);
                showStatus("Path copied. Send that file to your friends.");
            });
            Button stop = new Button("Stop sharing", Icons.of(Icons.STOP));
            stop.setOnAction(e -> stopAction.accept(shared.id()));

            HBox row = new HBox(12, new VBox(2, name, activity), gap, copy, stop);
            row.getStyleClass().add("row");
            setGraphic(row);
        }
    }
}
