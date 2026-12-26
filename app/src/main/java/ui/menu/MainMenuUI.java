package ui.menu;

import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.util.StringConverter;
import ui.manager.PreferencesManager;
import ui.utils.I18n;
import ui.utils.Language;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import ui.LibraryUI;
import ui.SharingUI;
import ui.manager.SceneManager;
import ui.utils.Animations;
import ui.utils.Icons;
import ui.utils.Utils;

import java.util.List;

/** The window: the screens and the side menu that moves between them. */
public class MainMenuUI {

    @FXML private StackPane root;
    @FXML private Node library;
    @FXML private Node sharing;
    // fx:include injects the controller of each screen as "<id>Controller"
    @FXML private LibraryUI libraryController;
    @FXML private SharingUI sharingController;
    @FXML private Region shade;
    @FXML private VBox drawer;
    @FXML private Button closeOption;
    @FXML private Button libraryOption;
    @FXML private Button sharingOption;
    @FXML private Button settingsOption;
    @FXML private Button exitOption;
    @FXML private Label languageLabel;
    @FXML private ComboBox<Language> language;

    private SceneManager screens;

    @FXML
    private void initialize() {
        screens = new SceneManager(library, sharing);
        libraryController.onMenu(this::open);
        sharingController.onMenu(this::open);
        closeOption.setGraphic(Icons.of(Icons.MENU));
        closeOption.setOnAction(e -> close());
        Animations.animateButton(closeOption);
        libraryOption.setOnAction(e -> go(library));
        sharingOption.setOnAction(e -> go(sharing));
        libraryOption.setGraphic(column(Icons.of(Icons.LIBRARY)));
        sharingOption.setGraphic(column(Icons.of(Icons.SHARE)));
        settingsOption.setGraphic(column(Icons.of(Icons.SETTINGS)));
        exitOption.setGraphic(column(Icons.of(Icons.EXIT)));
        libraryOption.textProperty().bind(I18n.bind("menu.library"));
        sharingOption.textProperty().bind(I18n.bind("menu.sharing"));
        settingsOption.textProperty().bind(I18n.bind("menu.settings"));
        exitOption.textProperty().bind(I18n.bind("menu.exit"));
        closeOption.accessibleTextProperty().bind(I18n.bind("menu"));
        languageLabel.textProperty().bind(I18n.bind("language"));
        chooseLanguage();
        shade.setOnMouseClicked(e -> close());
        List.of(libraryOption, sharingOption, settingsOption, exitOption)
                .forEach(Animations::animateButton);
        // Escape opens and closes the menu
        root.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                if (drawer.isVisible()) {
                    close();
                } else {
                    open();
                }
                e.consume();
            }
        });
    }

    // The icons share one centred column, so the words beside them line up
    private static StackPane column(Node picture) {
        StackPane column = new StackPane(picture);
        column.getStyleClass().add("menu-column");
        return column;
    }

    private void chooseLanguage() {
        language.getItems().setAll(Language.values());
        language.setValue(PreferencesManager.language());
        language.setConverter(names());
        language.valueProperty().addListener((property, before, after) -> {
            if (after != null && after != before) {
                I18n.use(after);
                // a new converter redraws the names, "System default" included
                language.setConverter(names());
            }
        });
    }

    private static StringConverter<Language> names() {
        return new StringConverter<>() {
            @Override
            public String toString(Language value) {
                return value == null ? "" : value.label();
            }

            @Override
            public Language fromString(String text) {
                return null; // the box cannot be typed in
            }
        };
    }

    public LibraryUI library() {
        return libraryController;
    }

    public SharingUI sharing() {
        return sharingController;
    }

    public void onSettings(Runnable action) {
        settingsOption.setOnAction(e -> {
            close();
            action.run();
        });
    }

    public void onExit(Runnable action) {
        exitOption.setOnAction(e -> {
            close();
            action.run();
        });
    }

    private void go(Node screen) {
        close();
        screens.switchTo(screen);
    }

    private void open() {
        Utils.setVisibleManaged(shade, true);
        Utils.setVisibleManaged(drawer, true);
        Animations.fadeIn(shade, 0);
        TranslateTransition slide = new TranslateTransition(Duration.millis(220), drawer);
        slide.setFromX(-300);
        slide.setToX(0);
        slide.play();
        libraryOption.requestFocus();
    }

    private void close() {
        Utils.setVisibleManaged(shade, false);
        Utils.setVisibleManaged(drawer, false);
        root.requestFocus();
    }
}
