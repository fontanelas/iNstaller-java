package ui;

import ui.utils.I18n;
import domain.InstalledGame;
import javafx.geometry.Bounds;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextInputControl;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.shape.Rectangle;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.stage.Window;

import ui.manager.AudioManager;
import ui.manager.PreferencesManager;
import ui.utils.Animations;
import ui.utils.Icons;
import ui.utils.Sound;
import ui.utils.UiThread;
import ui.utils.AppInfo;
import ui.utils.WindowFrame;
import ui.utils.Utils;

import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.Set;
import java.util.Objects;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Code behind library.fxml, the home screen. It only shows things and reports clicks; the logic belongs
 * to your controller. The show and confirm methods can be called from any thread.
 */
public class LibraryUI {

    @FXML private Button installButton;
    @FXML private Button downloadButton;
    @FXML private Button createButton;
    @FXML private Button menuButton;
    @FXML private MenuButton manageButton;
    @FXML private MenuItem editItem;
    @FXML private MenuItem uninstallItem;
    @FXML private StackPane root;
    @FXML private HBox header;
    @FXML private ImageView backdrop;
    @FXML private Button playButton;
    @FXML private TextField search;
    @FXML private ScrollPane scroll;
    @FXML private HBox grid;
    @FXML private Label emptyMessage;
    @FXML private VBox emptyState;
    @FXML private HBox emptyActions;
    @FXML private Button addTile;
    @FXML private Button emptyInstallButton;
    @FXML private Button emptyDownloadButton;
    @FXML private VBox details;
    @FXML private HBox taskBar;
    @FXML private Label detailName;
    @FXML private Label detailFolder;
    @FXML private Label status;
    @FXML private Label percent;
    @FXML private Label torrent;
    @FXML private ProgressBar progress;

    // the fonts must be loaded before the style sheet asks for them by name
    static {
        for (String file : List.of("Outfit-Regular.ttf", "Outfit-SemiBold.ttf")) {
            Font.loadFont(LibraryUI.class.getResource("/ui/fonts/" + file).toExternalForm(), 14);
        }
    }

    // Covers are decoded at twice the size of a card, to stay sharp on scaled screens
    private static final double COVER_WIDTH = 288;
    private static final double COVER_HEIGHT = 432;
    // background images are large, so only the last few are kept
    private static final int HEROES_KEPT = 3;
    // cards this close to the visible part of the shelf already get their cover
    private static final double AHEAD = 320;
    private static final Image NO_COVER = new Image(
            LibraryUI.class.getResource("/ui/no-cover.png").toExternalForm(),
            COVER_WIDTH, COVER_HEIGHT, true, true);

    // only what can be seen is kept decoded: the covers in view and the latest heroes
    private final Map<Path, Image> coverImages = new HashMap<>();
    private final Map<Path, Image> heroImages = new LinkedHashMap<>(8, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Path, Image> eldest) {
            return size() > HEROES_KEPT;
        }
    };
    private final ToggleGroup selection = new ToggleGroup();
    // by game name
    private final Map<String, Path> covers = new HashMap<>();
    private final Map<String, Path> heroes = new HashMap<>();
    private boolean updatingCovers;
    private List<InstalledGame> games = List.of();
    private String showcased;
    private boolean rebuilding;
    private boolean busy;
    private Runnable attention = () -> { };
    private Consumer<String> finished = message -> { };

    @FXML
    private void initialize() {
        menuButton.setGraphic(Icons.of(Icons.MENU));
        createButton.setGraphic(Icons.of(Icons.NEW_PACK));
        downloadButton.setGraphic(Icons.of(Icons.DOWNLOAD));
        installButton.setGraphic(Icons.of(Icons.INSTALL));
        playButton.setGraphic(Icons.of(Icons.PLAY));
        manageButton.setGraphic(Icons.of(Icons.MORE));
        editItem.setGraphic(Icons.of(Icons.EDIT));
        uninstallItem.setGraphic(Icons.of(Icons.TRASH));
        emptyInstallButton.setGraphic(Icons.of(Icons.INSTALL));
        emptyDownloadButton.setGraphic(Icons.of(Icons.DOWNLOAD));
        translate();
        I18n.onChange(this::refresh);
        // the empty screen offers the same actions as the header
        addTile.setOnAction(e -> installButton.fire());
        emptyInstallButton.setOnAction(e -> installButton.fire());
        emptyDownloadButton.setOnAction(e -> downloadButton.fire());
        for (Node button : List.of(menuButton, installButton, downloadButton, createButton,
                playButton, manageButton, addTile, emptyInstallButton, emptyDownloadButton)) {
            Animations.animateButton(button);
        }
        search.textProperty().addListener((property, before, after) -> refresh());
        selection.selectedToggleProperty().addListener((property, before, after) -> {
            if (rebuilding) {
                return;
            }
            if (after == null && before != null) {
                before.setSelected(true); // clicking the selected game again keeps it
                return;
            }
            AudioManager.play(Sound.SELECT);
            updateSelection();
        });
        // the backdrop fills the screen whatever the window size, cut at the edges
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(root.widthProperty());
        clip.heightProperty().bind(root.heightProperty());
        root.setClip(clip);
        root.widthProperty().addListener((property, before, after) -> layoutBackdrop());
        root.heightProperty().addListener((property, before, after) -> layoutBackdrop());
        header.heightProperty().addListener((property, before, after) -> layoutBackdrop());
        // arrows move along the games and Enter plays, as with a controller
        root.addEventFilter(KeyEvent.KEY_PRESSED, this::navigate);
        // keeps the row as wide as the window
        scroll.viewportBoundsProperty().addListener((property, before, after) -> grid.setMinWidth(after.getWidth()));
        // the mouse wheel moves along the shelf
        scroll.addEventFilter(ScrollEvent.SCROLL, e -> {
            double hidden = grid.getWidth() - scroll.getViewportBounds().getWidth();
            if (hidden > 0) {
                scroll.setHvalue(scroll.getHvalue() - (e.getDeltaY() + e.getDeltaX()) / hidden);
                e.consume();
            }
        });
        scroll.hvalueProperty().addListener((property, before, after) -> requestCovers());
        scroll.viewportBoundsProperty().addListener((property, before, after) -> requestCovers());
        refresh();
    }

    // the texts of the screen that do not depend on the games
    private void translate() {
        search.promptTextProperty().bind(I18n.bind("library.search"));
        createButton.textProperty().bind(I18n.bind("library.create"));
        downloadButton.textProperty().bind(I18n.bind("library.download"));
        installButton.textProperty().bind(I18n.bind("library.install"));
        playButton.textProperty().bind(I18n.bind("library.play"));
        manageButton.textProperty().bind(I18n.bind("library.manage"));
        editItem.textProperty().bind(I18n.bind("library.edit"));
        uninstallItem.textProperty().bind(I18n.bind("library.uninstall"));
        emptyInstallButton.textProperty().bind(I18n.bind("library.install"));
        emptyDownloadButton.textProperty().bind(I18n.bind("library.download"));
        menuButton.accessibleTextProperty().bind(I18n.bind("menu"));
        addTile.accessibleTextProperty().bind(I18n.bind("library.install"));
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

    /** The button that opens the side menu. */
    public void onMenu(Runnable action) {
        menuButton.setOnAction(e -> action.run());
    }

    public void onPlay(Runnable action) {
        playButton.setOnAction(e -> action.run());
    }

    /** "Edit" in the menu of the selected game. */
    public void onEdit(Runnable action) {
        editItem.setOnAction(e -> action.run());
    }

    /** "Uninstall" in the menu of the selected game. */
    public void onUninstall(Runnable action) {
        uninstallItem.setOnAction(e -> action.run());
    }

    /** Called before a dialog opens on its own, to bring the window back if needed. */
    public void onAttention(Runnable action) {
        attention = action;
    }

    /** Called with the message of each task that ends. */
    public void onFinished(Consumer<String> action) {
        finished = action;
    }

    /** What is being done right now, if anything. */
    public Optional<String> busyWith() {
        return busy ? Optional.of(status.getText()) : Optional.empty();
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

    /** Selects a game of the shelf, if it is there. */
    public void selectGame(String name) {
        UiThread.run(() -> selection.getToggles().stream()
                .filter(card -> ((InstalledGame) card.getUserData()).name().equals(name))
                .findFirst()
                .ifPresent(card -> {
                    selection.selectToggle(card);
                    showDetails((InstalledGame) card.getUserData());
                }));
    }

    /** Drops the images of a game, so that old ones are not shown after an edit. */
    public void forgetCover(String gameName) {
        UiThread.run(() -> {
            Path cover = covers.remove(gameName);
            if (cover != null) {
                coverImages.remove(cover);
            }
            Path hero = heroes.remove(gameName);
            if (hero != null) {
                heroImages.remove(hero);
            }
            refresh();
        });
    }

    /** Wide image of a game, shown behind everything while it is selected. */
    public void showHero(String gameName, Path file) {
        UiThread.run(() -> {
            heroes.put(gameName, file);
            updateSelection();
        });
    }

    /** Cover of a game, ideally 600x900, from an image file. Without one a placeholder is shown. */
    public void showCover(String gameName, Path file) {
        UiThread.run(() -> {
            covers.put(gameName, file);
            requestCovers();
            updateSelection();
        });
    }

    // Read in the background the first time it is needed; null without a file
    private Image coverImage(Path file) {
        return file == null ? null : coverImages.computeIfAbsent(file, path ->
                new Image(path.toUri().toString(), COVER_WIDTH, COVER_HEIGHT, true, true, true));
    }

    private Image heroImage(Path file) {
        if (file == null) {
            return null;
        }
        Image image = heroImages.computeIfAbsent(file,
                path -> new Image(path.toUri().toString(), 1920, 1080, true, true));
        return image.isError() ? null : image;
    }

    // Several changes arrive together, so the shelf is looked at once, after the layout
    private void requestCovers() {
        if (!updatingCovers) {
            updatingCovers = true;
            Platform.runLater(this::updateCovers);
        }
    }

    // Gives a cover to the cards in view and takes it from the others, to free the memory
    private void updateCovers() {
        updatingCovers = false;
        double width = scroll.getViewportBounds().getWidth();
        double start = Math.max(0, grid.getWidth() - width) * scroll.getHvalue();
        Set<Path> used = new HashSet<>();
        for (Node node : grid.getChildren()) {
            ToggleButton card = (ToggleButton) node;
            Bounds place = card.getBoundsInParent();
            boolean inView = place.getWidth() > 0
                    && place.getMaxX() > start - AHEAD && place.getMinX() < start + width + AHEAD;
            InstalledGame game = (InstalledGame) card.getUserData();
            Path file = inView ? covers.get(game.name()) : null;
            StackPane box = (StackPane) card.getGraphic();
            if (!Objects.equals(box.getUserData(), file)) {
                box.setUserData(file);
                fillCover(box, game, coverImage(file), 144, 216);
            }
            if (file != null) {
                used.add(file);
            }
        }
        // without a hero, the cover of the chosen game is also behind the screen
        selectedGame().map(game -> covers.get(game.name())).ifPresent(used::add);
        coverImages.keySet().retainAll(used);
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
            Utils.setVisibleManaged(percent, false);
            Utils.setVisibleManaged(torrent, false);
            showTaskBar(true);
            updateSelection();
        });
    }

    /** Percentage of the current task, from 0 to 100. */
    public void showProgress(int percent) {
        UiThread.run(() -> {
            Animations.moveTo(progress, percent / 100.0);
            this.percent.setText(percent + " %");
            Utils.setVisibleManaged(this.percent, true);
        });
    }

    /** Peers, speed and time left of the download in progress. */
    public void showTorrent(String text) {
        UiThread.run(() -> {
            torrent.setText(text);
            Utils.setVisibleManaged(torrent, true);
        });
    }

    /** A line at the bottom that does not change what is busy. */
    public void showNotice(String message) {
        UiThread.run(() -> {
            if (!busy) {
                status.setText(message);
                showTaskBar(true);
            }
        });
    }

    /** Ends the busy state. */
    public void showReady(String message) {
        UiThread.run(() -> {
            busy = false;
            status.setText(message);
            Animations.fadeIn(status, 0);
            progress.setVisible(false);
            Utils.setVisibleManaged(percent, false);
            Utils.setVisibleManaged(torrent, false);
            showTaskBar(!message.isBlank());
            updateSelection();
            finished.accept(message);
        });
    }

    public void showError(String message) {
        UiThread.run(() -> {
            AudioManager.play(Sound.ERROR);
            alert(Alert.AlertType.ERROR, message).showAndWait();
        });
    }

    /** Yes or no question. A background thread waits here for the answer. */
    public boolean confirm(String question) {
        return UiThread.ask(() -> {
            AudioManager.play(Sound.WARNING);
            return alert(Alert.AlertType.CONFIRMATION, question)
                    .showAndWait().filter(ButtonType.OK::equals).isPresent();
        });
    }

    /**
     * A question with its own answers, for actions that cannot be undone: Enter and
     * closing the dialog both mean no. A background thread waits here for the answer.
     */
    public boolean confirm(String question, String yes, String no) {
        return UiThread.ask(() -> {
            ButtonType accept = new ButtonType(yes, ButtonBar.ButtonData.OK_DONE);
            ButtonType refuse = new ButtonType(no, ButtonBar.ButtonData.CANCEL_CLOSE);
            Alert alert = alert(Alert.AlertType.CONFIRMATION, question);
            alert.getButtonTypes().setAll(accept, refuse);
            AudioManager.play(Sound.INFO);
            ((Button) alert.getDialogPane().lookupButton(accept)).setDefaultButton(false);
            ((Button) alert.getDialogPane().lookupButton(refuse)).setDefaultButton(true);
            return alert.showAndWait().filter(accept::equals).isPresent();
        });
    }

    private Alert alert(Alert.AlertType type, String message) {
        attention.run();
        Alert alert = new Alert(type, message);
        FormDialog.translateButtons(alert.getDialogPane());
        alert.initOwner(window());
        WindowFrame.decorate(alert, AppInfo.NAME);
        PreferencesManager.applyTheme(alert.getDialogPane().getStylesheets());
        return alert;
    }

    // The bar at the bottom only takes space when it has something to say
    private void showTaskBar(boolean visible) {
        Utils.setVisibleManaged(taskBar, visible);
    }

    // Rebuilds the shelf with the games that match the search
    private void refresh() {
        InstalledGame selected = selectedGame().orElse(null);
        String query = search.getText().trim().toLowerCase();
        rebuilding = true;
        selection.selectToggle(null);
        selection.getToggles().clear();
        grid.getChildren().clear();

        ToggleButton keep = null;
        for (InstalledGame game : games) {
            if (game.name().toLowerCase().contains(query)) {
                ToggleButton card = card(game);
                grid.getChildren().add(card);
                if (keep == null || game.equals(selected)) {
                    keep = card;
                }
            }
        }
        // there is always a game in the showcase while the shelf has one
        if (keep != null) {
            keep.setSelected(true);
        }
        rebuilding = false;
        requestCovers();

        emptyMessage.setText(games.isEmpty()
                ? I18n.t("library.empty")
                : I18n.t("library.noMatch"));
        emptyState.setVisible(keep == null);
        Utils.setVisibleManaged(addTile, games.isEmpty());
        Utils.setVisibleManaged(emptyActions, games.isEmpty());
        Utils.setVisibleManaged(scroll, !games.isEmpty());
        updateSelection();
    }

    private ToggleButton card(InstalledGame game) {
        StackPane cover = new StackPane();
        cover.getStyleClass().add("cover");
        fillCover(cover, game, null, 144, 216);

        ToggleButton card = new ToggleButton(null, cover);
        card.getStyleClass().setAll("card");
        card.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        card.setFocusTraversable(false); // the arrows are handled by the screen
        card.setContextMenu(contextMenu(card));
        card.setAccessibleText(game.name());
        card.setTooltip(new Tooltip(game.name()));
        card.setUserData(game);
        // its place is only known after the layout
        card.boundsInParentProperty().addListener((property, before, after) -> requestCovers());
        card.setToggleGroup(selection);
        Animations.liftWhenActive(card);
        return card;
    }

    // Right click on a game: the same options as its Manage button
    private ContextMenu contextMenu(ToggleButton card) {
        MenuItem edit = new MenuItem(I18n.t("library.edit"), Icons.of(Icons.EDIT));
        edit.setOnAction(e -> {
            card.setSelected(true);
            editItem.fire();
        });
        MenuItem uninstall = new MenuItem(I18n.t("library.uninstall"), Icons.of(Icons.TRASH));
        uninstall.setOnAction(e -> {
            card.setSelected(true);
            uninstallItem.fire();
        });
        ContextMenu menu = new ContextMenu(edit, uninstall);
        menu.setOnShowing(e -> {
            edit.setDisable(busy);
            uninstall.setDisable(busy);
        });
        return menu;
    }

    // Behind everything: the hero of the selected game or, without one, its cover, large and blurred
    private void showBackdrop(Image hero, Image cover) {
        Image image = hero != null ? hero : cover;
        if (backdrop.getImage() == image) {
            return;
        }
        backdrop.setImage(image);
        backdrop.setEffect(hero != null ? null : new GaussianBlur(48));
        root.getStyleClass().remove("with-hero");
        if (hero != null) {
            root.getStyleClass().add("with-hero");
        }
        layoutBackdrop();
        if (image != null) {
            Animations.fadeIn(backdrop.getParent(), 0);
        }
    }

    // Pictures stay below the top bar, which only ever shows the background of the theme
    private void layoutBackdrop() {
        double width = root.getWidth();
        double top = header.getHeight();
        Image image = backdrop.getImage();
        boolean hero = root.getStyleClass().contains("with-hero");

        Rectangle area = new Rectangle(0, top, width, Math.max(0, root.getHeight() - top));
        if (hero) {
            // fainter on the left, where the name of the game is
            area.setFill(fade(true, new Stop(0, Color.gray(0, 0.25)), new Stop(0.55, Color.BLACK)));
        }
        backdrop.getParent().setClip(area);
        backdrop.setClip(null);
        backdrop.setViewport(null);
        if (image == null || width <= 0) {
            return;
        }
        if (!hero) {
            backdrop.setFitWidth(width + 120);
            backdrop.setLayoutX(-60);
            backdrop.setLayoutY(-200);
            return;
        }
        // a band under the top bar, the full width; cut above and below if it would get too tall
        double height = Math.min(width * image.getHeight() / image.getWidth(), root.getHeight() * 0.55);
        double shown = image.getWidth() * height / width;
        backdrop.setViewport(new Rectangle2D(0, (image.getHeight() - shown) / 2, image.getWidth(), shown));
        backdrop.setFitWidth(width);
        backdrop.setLayoutX(0);
        backdrop.setLayoutY(top);
        // fades out towards the bottom, into the background of the theme
        Rectangle band = new Rectangle(width, height);
        band.setFill(fade(false, new Stop(0.45, Color.BLACK), new Stop(1, Color.TRANSPARENT)));
        backdrop.setClip(band);
    }

    private static LinearGradient fade(boolean horizontal, Stop... stops) {
        return new LinearGradient(0, 0, horizontal ? 1 : 0, horizontal ? 0 : 1, true, CycleMethod.NO_CYCLE, stops);
    }

    private void navigate(KeyEvent event) {
        if (event.getTarget() instanceof TextInputControl) {
            return;
        }
        int selected = grid.getChildren().indexOf((Node) selection.getSelectedToggle());
        if (event.getCode() == KeyCode.LEFT || event.getCode() == KeyCode.RIGHT) {
            int next = selected + (event.getCode() == KeyCode.LEFT ? -1 : 1);
            if (next >= 0 && next < grid.getChildren().size()) {
                selection.selectToggle((ToggleButton) grid.getChildren().get(next));
                double hidden = grid.getWidth() - scroll.getViewportBounds().getWidth();
                if (hidden > 0) {
                    scroll.setHvalue((double) next / (grid.getChildren().size() - 1));
                }
            }
            event.consume();
        } else if (event.getCode() == KeyCode.ENTER && selected >= 0 && !(event.getTarget() instanceof ButtonBase)) {
            playButton.fire();
            event.consume();
        }
    }

    // The cover image, or the grey picture with the name of the game
    private void fillCover(StackPane box, InstalledGame game, Image image, double width, double height) {
        ImageView view = new ImageView(image != null ? image : NO_COVER);
        view.setFitWidth(width);
        view.setFitHeight(height);
        box.getChildren().setAll(view);
        if (image == null) {
            Label name = new Label(game.name());
            name.setWrapText(true);
            name.getStyleClass().add("placeholder");
            box.getChildren().add(name);
        }
    }

    private void updateSelection() {
        Optional<InstalledGame> game = selectedGame();
        showDetails(game.orElse(null));
        installButton.setDisable(busy);
        downloadButton.setDisable(busy);
        createButton.setDisable(busy);
        playButton.setDisable(busy);
        manageButton.setDisable(busy);
        addTile.setDisable(busy);
        emptyActions.setDisable(busy);
    }

    private void showDetails(InstalledGame game) {
        details.setVisible(game != null);
        if (game == null) {
            showcased = null;
            showBackdrop(null, null);
            return;
        }
        Image hero = heroImage(heroes.get(game.name()));
        showBackdrop(hero, hero != null ? null : coverImage(covers.get(game.name())));
        detailName.setText(game.name());
        detailFolder.setText(game.version() == null
                ? game.folder().toString()
                : I18n.t("library.version", game.version()) + "  \u00b7  " + game.folder());
        if (!game.name().equals(showcased)) {
            showcased = game.name();
            Animations.reveal(details);
        }
    }
}
