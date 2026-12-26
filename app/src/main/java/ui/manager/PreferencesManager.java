package ui.manager;

import ui.utils.Language;
import javafx.collections.ObservableList;
import ui.utils.Theme;

import java.util.prefs.Preferences;

/** What the user chose about the interface. */
public final class PreferencesManager {

    private static final Preferences PREFERENCES = Preferences.userRoot().node("iNstaller");

    private PreferencesManager() {
    }

    public static Theme theme() {
        try {
            return Theme.valueOf(PREFERENCES.get("theme", Theme.GRAPHITE.name()));
        } catch (IllegalArgumentException e) {
            return Theme.GRAPHITE;
        }
    }

    public static void setTheme(Theme theme) {
        PREFERENCES.put("theme", theme.name());
    }

    public static Language language() {
        try {
            return Language.valueOf(PREFERENCES.get("language", Language.SYSTEM.name()));
        } catch (IllegalArgumentException e) {
            return Language.SYSTEM;
        }
    }

    public static void setLanguage(Language language) {
        PREFERENCES.put("language", language.name());
    }

    /** Whether the interface makes sounds; true until turned off. */
    public static boolean sounds() {
        return PREFERENCES.getBoolean("sounds", true);
    }

    public static void setSounds(boolean sounds) {
        PREFERENCES.putBoolean("sounds", sounds);
    }

    /** Whether closing the window leaves running tasks going; true until turned off. */
    public static boolean keepInBackground() {
        return PREFERENCES.getBoolean("keepInBackground", true);
    }

    public static void setKeepInBackground(boolean keep) {
        PREFERENCES.putBoolean("keepInBackground", keep);
    }

    /** Puts the common style and the chosen theme on a scene or dialog. */
    public static void applyTheme(ObservableList<String> stylesheets) {
        stylesheets.setAll(resource("/ui/style.css"),
                resource("/ui/themes/" + theme().name().toLowerCase() + ".css"));
    }

    private static String resource(String path) {
        return PreferencesManager.class.getResource(path).toExternalForm();
    }
}
