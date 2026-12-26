package ui;

import ui.utils.I18n;
import controller.CreatePackController;
import controller.InstallController;
import controller.LibraryController;
import controller.SettingsController;
import controller.SharingController;
import domain.Library;
import domain.TrustedKeys;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import services.InstallService;
import services.UninstallService;
import store.JsonStore;
import store.SettingsStore;
import store.Store;
import ui.manager.AudioManager;
import ui.manager.BackgroundManager;
import ui.manager.PreferencesManager;
import ui.menu.MainMenuUI;
import ui.utils.AppInfo;
import ui.utils.WindowFrame;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Optional;

/** Opens the main window and creates the controllers. */
public class App extends Application {

    private SharingController sharing;
    private LibraryUI libraryView;
    private BackgroundManager background;

    @Override
    public void start(Stage stage) throws IOException {
        AudioManager.preload();
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/ui/menu/main-menu.fxml"));
        Parent root = loader.load();
        MainMenuUI menu = loader.getController();
        createControllers(menu);
        keepWorkingWhenClosed(stage, menu);

        Scene scene = new Scene(WindowFrame.wrap(stage, root), 1160, 800);
        PreferencesManager.applyTheme(scene.getStylesheets());
        stage.setTitle(AppInfo.NAME);
        stage.getIcons().add(new Image(App.class.getResource("/ui/app-icon.png").toExternalForm()));
        stage.setMinWidth(960);
        stage.setMinHeight(740);
        stage.setScene(scene);
        stage.show();
        root.requestFocus(); // otherwise the first button starts with the focus border
    }

    @Override
    public void stop() {
        background.dispose();
        sharing.close();
    }

    private void keepWorkingWhenClosed(Stage stage, MainMenuUI menu) {
        libraryView = menu.library();
        background = new BackgroundManager(stage, libraryView, () -> libraryView.busyWith()
                .or(() -> sharing.isSharing() ? Optional.of(I18n.t("background.sharing")) : Optional.empty()));
        stage.setOnCloseRequest(e -> {
            e.consume(); // the manager decides
            background.close();
        });
        menu.onExit(background::exit);
        libraryView.onAttention(() -> {
            if (!stage.isShowing()) {
                background.show();
            }
        });
        libraryView.onFinished(background::notifyIfHidden);
    }

    // The only place that knows which stores and services each controller gets
    private void createControllers(MainMenuUI menu) {
        Path data = Path.of(System.getenv("LOCALAPPDATA"), "iNstaller");
        Store<Library> libraryStore = new JsonStore<>(data.resolve("library.json"),
                Library.class, () -> new Library(new HashMap<>()));
        Store<TrustedKeys> trustStore = new JsonStore<>(data.resolve("trusted-keys.json"),
                TrustedKeys.class, () -> new TrustedKeys(new HashSet<>()));
        SettingsStore settingsStore = new SettingsStore(SettingsStore.defaultFile());

        LibraryController library = new LibraryController(menu.library(), libraryStore,
                new UninstallService(libraryStore));
        sharing = new SharingController(menu.sharing());
        new InstallController(menu.library(), new InstallService(libraryStore, trustStore),
                settingsStore, library, sharing::isSharing);
        new CreatePackController(menu.library());
        new SettingsController(menu, settingsStore);
        library.showLibrary();
    }
}
