package ui.utils;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import ui.manager.PreferencesManager;

import java.util.Locale;
import java.util.ResourceBundle;

/**
 * The texts of the interface in the chosen language, from ui/i18n. Anything without a
 * translation is shown in English. Changing the language updates what is on screen.
 */
public final class I18n {

    private static final ObjectProperty<ResourceBundle> TEXTS =
            new SimpleObjectProperty<>(load(PreferencesManager.language()));

    private I18n() {
    }

    /** The text of a key, with {0}, {1}... replaced by the arguments. */
    public static String t(String key, Object... args) {
        String text = TEXTS.get().getString(key);
        for (int i = 0; i < args.length; i++) {
            text = text.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return text;
    }

    /** A text that follows the language, for what stays on screen. */
    public static StringBinding bind(String key) {
        return Bindings.createStringBinding(() -> t(key), TEXTS);
    }

    /** Runs after each change of language. */
    public static void onChange(Runnable action) {
        TEXTS.addListener((property, before, after) -> action.run());
    }

    /** Remembers the language and changes to it. */
    public static void use(Language language) {
        PreferencesManager.setLanguage(language);
        TEXTS.set(load(language));
    }

    private static ResourceBundle load(Language language) {
        String code = language.code() != null ? language.code() : Locale.getDefault().getLanguage();
        // without fallback, choosing English on a Portuguese system stays in English
        return ResourceBundle.getBundle("ui.i18n.messages", Locale.of(code),
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
    }
}
