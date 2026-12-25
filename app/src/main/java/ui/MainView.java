package ui;

import domain.InstalledGame;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Code behind main.fxml. It only shows things and reports clicks; the logic belongs
 * to your controller. The show and confirm methods can be called from any thread.
 */
public class MainView {

    @FXML private Button installButton;
    @FXML private Button downloadButton;
    @FXML private Button createButton;
    @FXML private Button settingsButton;
    @FXML private Button playButton;
    @FXML private Button removeButton;
    @FXML private TextField search;
    @FXML private ScrollPane scroll;
    @FXML private TilePane grid;
    @FXML private Label emptyMessage;
    @FXML private VBox details;
    @FXML private HBox taskBar;
    @FXML private StackPane detailCover;
    @FXML private Label detailName;
    @FXML private Label detailSteam;
    @FXML private Label detailFolder;
    @FXML private Label status;
    @FXML private ProgressBar progress;
    @FXML private ComboBox<Theme> themeBox;

    private final ToggleGroup selection = new ToggleGroup();
    private final Map<String, Image> covers = new HashMap<>();
    private List<InstalledGame> games = List.of();
    private final Set<String> shown = new HashSet<>();
    private boolean busy;

    @FXML
    private void initialize() {
        themeBox.getItems().setAll(Theme.values());
        themeBox.setValue(Theme.saved());
        themeBox.valueProperty().addListener((property, before, theme) -> {
            theme.save();
            theme.applyTo(themeBox.getScene().getStylesheets());
            Animations.fadeIn(themeBox.getScene().getRoot(), 0);
        });
        search.textProperty().addListener((property, before, after) -> refresh());
        selection.selectedToggleProperty().addListener((property, before, after) -> updateSelection());
        refresh();
    }

    public void onInstall(Runnable action) {
        installButton.setOnAction(e -> action.run());
    }

    public void onDownload(Runnable action) {
        downloadButton.setOnAction(e -> action.run());
    }

    public void onCreatePack(Runnable action) {
        createButton.setOnAction(e -> action.run());
    }

    public void onSettings(Runnable action) {
        settingsButton.setOnAction(e -> action.run());
    }

    public void onPlay(Runnable action) {
        playButton.setOnAction(e -> action.run());
    }

    public void onRemove(Runnable action) {
        removeButton.setOnAction(e -> action.run());
    }

    /** The window, to open dialogs over it. */
    public Window window() {
        return grid.getScene().getWindow();
    }

    /** Replaces the games shown. */
    public void showGames(Collection<InstalledGame> installed) {
        List<InstalledGame> copy = List.copyOf(installed);
        UiThread.run(() -> {
            games = copy;
            refresh();
        });
    }

    /** Cover of a game, ideally 600x900. Without one a placeholder is shown. */
    public void showCover(String gameName, Image cover) {
        UiThread.run(() -> {
            covers.put(gameName, cover);
            refresh();
        });
    }

    /** Game selected in the grid. */
    public Optional<InstalledGame> selectedGame() {
        return Optional.ofNullable(selection.getSelectedToggle())
                .map(card -> (InstalledGame) card.getUserData());
    }

    /** Disables the buttons and shows a progress bar without a percentage yet. */
    public void showBusy(String message) {
        UiThread.run(() -> {
            busy = true;
            status.setText(message);
            progress.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
            progress.setVisible(true);
            showTaskBar(true);
            updateSelection();
        });
    }

    /** Percentage of the current task, from 0 to 100. */
    public void showProgress(int percent) {
        UiThread.run(() -> Animations.moveTo(progress, percent / 100.0));
    }

    /** Ends the busy state. */
    public void showReady(String message) {
        UiThread.run(() -> {
            busy = false;
            status.setText(message);
            Animations.fadeIn(status, 0);
            progress.setVisible(false);
            showTaskBar(!message.isBlank());
            updateSelection();
        });
    }

    public void showError(String message) {
        UiThread.run(() -> alert(Alert.AlertType.ERROR, message).showAndWait());
    }

    /** Yes or no question. A background thread waits here for the answer. */
    public boolean confirm(String question) {
        return UiThread.ask(() -> alert(Alert.AlertType.CONFIRMATION, question)
                .showAndWait().filter(ButtonType.OK::equals).isPresent());
    }

    private Alert alert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type, message);
        alert.initOwner(window());
        alert.setHeaderText(null);
        Theme.saved().applyTo(alert.getDialogPane().getStylesheets());
        return alert;
    }

    // The bar at the bottom only takes space when it has something to say
    private void showTaskBar(boolean visible) {
        taskBar.setVisible(visible);
        taskBar.setManaged(visible);
    }

    // Rebuilds the cards of the games that match the search
    private void refresh() {
        InstalledGame selected = selectedGame().orElse(null);
        String query = search.getText().trim().toLowerCase();
        selection.selectToggle(null);
        selection.getToggles().clear();
        grid.getChildren().clear();

        for (InstalledGame game : games) {
            if (game.name().toLowerCase().contains(query)) {
                ToggleButton card = card(game);
                grid.getChildren().add(card);
                card.setSelected(game.equals(selected));
                if (shown.add(game.name())) {
                    // only games seen for the first time slide in, so typing does not flicker
                    Animations.slideIn(card, grid.getChildren().size() - 1);
                }
            }
        }
        boolean empty = grid.getChildren().isEmpty();
        emptyMessage.setText(games.isEmpty()
                ? "No games yet. Install a pack or download one."
                : "No game matches your search.");
        emptyMessage.setVisible(empty);
        scroll.setVisible(!empty);
        updateSelection();
    }

    private ToggleButton card(InstalledGame game) {
        StackPane cover = new StackPane();
        cover.getStyleClass().add("cover");
        fillCover(cover, game, 160, 240);

        ToggleButton card = new ToggleButton(game.name(), cover);
        card.getStyleClass().setAll("card");
        card.setContentDisplay(ContentDisplay.TOP);
        card.setAlignment(javafx.geometry.Pos.TOP_LEFT);
        card.setMaxWidth(180);
        card.setPrefWidth(180);
        card.setUserData(game);
        card.setToggleGroup(selection);
        Animations.liftOnHover(card);
        return card;
    }

    // The cover image, or the initial of the game when there is none
    private void fillCover(StackPane box, InstalledGame game, double width, double height) {
        Image image = covers.get(game.name());
        if (image != null) {
            ImageView view = new ImageView(image);
            view.setFitWidth(width);
            view.setFitHeight(height);
            box.getChildren().setAll(view);
        } else {
            Label initial = new Label(game.name().isEmpty() ? "" : game.name().substring(0, 1).toUpperCase());
            initial.getStyleClass().add("initial");
            box.getChildren().setAll(initial);
        }
    }

    private void updateSelection() {
        Optional<InstalledGame> game = selectedGame();
        showDetails(game.orElse(null));
        installButton.setDisable(busy);
        downloadButton.setDisable(busy);
        createButton.setDisable(busy);
        settingsButton.setDisable(busy);
        playButton.setDisable(busy);
        removeButton.setDisable(busy);
    }

    // The panel on the right only exists while a game is selected
    private void showDetails(InstalledGame game) {
        boolean opening = game != null && !details.isVisible();
        details.setVisible(game != null);
        details.setManaged(game != null);
        if (game == null) {
            return;
        }
        fillCover(detailCover, game, 200, 300);
        detailName.setText(game.name());
        detailSteam.setText(game.steamId() > 0 ? "Steam ID " + game.steamId() : "Not on Steam");
        detailFolder.setText(game.folder().toString());
        if (opening) {
            Animations.slideFromRight(details);
        }
    }
}
