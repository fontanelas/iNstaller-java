package ui.manager;

import ui.utils.I18n;
import javafx.application.Platform;
import javafx.stage.Stage;
import ui.LibraryUI;
import ui.utils.AppInfo;

import javax.imageio.ImageIO;
import java.awt.AWTException;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.io.IOException;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Closing the window while something is running: the program stays next to the
 * clock or, if the user turned that off, warns before stopping it.
 * Use it on the interface thread.
 */
public final class BackgroundManager {

    private final Stage stage;
    private final LibraryUI view;
    private final Supplier<Optional<String>> work;
    private TrayIcon icon;

    /**
     * @param work describes what is running; empty when nothing is
     */
    public BackgroundManager(Stage stage, LibraryUI view, Supplier<Optional<String>> work) {
        this.stage = stage;
        this.view = view;
        this.work = work;
        // hiding the window must not end the program
        Platform.setImplicitExit(false);
    }

    /** The close button of the window. */
    public void close() {
        if (work.get().isPresent() && PreferencesManager.keepInBackground() && hide()) {
            return;
        }
        exit();
    }

    /** "Exit": ends the program, after asking if that would stop something. */
    public void exit() {
        Optional<String> running = work.get();
        if (running.isEmpty() || view.confirm(I18n.t("background.confirm", running.get()))) {
            dispose();
            Platform.exit();
        }
    }

    /** Brings the window back, if it is hidden. */
    public void show() {
        dispose();
        stage.show();
        stage.setIconified(false);
        stage.toFront();
    }

    /** A notification, only while the window is hidden. */
    public void notifyIfHidden(String message) {
        if (icon != null && !message.isBlank()) {
            icon.displayMessage(AppInfo.NAME, message, TrayIcon.MessageType.INFO);
        }
    }

    /** Removes the icon next to the clock. */
    public void dispose() {
        if (icon != null) {
            SystemTray.getSystemTray().remove(icon);
            icon = null;
        }
    }

    // False if there is no place next to the clock, so the window stays
    private boolean hide() {
        if (!SystemTray.isSupported()) {
            return false;
        }
        try {
            TrayIcon tray = new TrayIcon(ImageIO.read(BackgroundManager.class.getResource("/ui/app-icon.png")),
                    AppInfo.NAME);
            tray.setImageAutoSize(true);
            // the events of the icon arrive outside the interface thread
            tray.addActionListener(e -> Platform.runLater(this::show));
            MenuItem open = new MenuItem(I18n.t("background.open"));
            open.addActionListener(e -> Platform.runLater(this::show));
            MenuItem exit = new MenuItem(I18n.t("menu.exit"));
            exit.addActionListener(e -> Platform.runLater(() -> {
                show();
                exit();
            }));
            PopupMenu menu = new PopupMenu();
            menu.add(open);
            menu.add(exit);
            tray.setPopupMenu(menu);
            SystemTray.getSystemTray().add(tray);
            icon = tray;
        } catch (IOException | AWTException e) {
            return false;
        }
        stage.hide();
        notifyIfHidden(I18n.t("background.working"));
        return true;
    }
}
