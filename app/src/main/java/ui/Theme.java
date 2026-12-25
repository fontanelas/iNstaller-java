package ui;

import javafx.collections.ObservableList;


import java.util.prefs.Preferences;

/** Colour themes. Each one is a small CSS file in ui/themes. */
enum Theme {

    MIDNIGHT("Midnight"),
    LIGHT("Light"),
    NORD("Nord"),
    PLUM("Plum"),
    FOREST("Forest");

    private static final Preferences PREFERENCES = Preferences.userNodeForPackage(Theme.class);

    private final String label;

    Theme(String label) {
        this.label = label;
    }

    static Theme saved() {
        try {
            return valueOf(PREFERENCES.get("theme", MIDNIGHT.name()));
        } catch (IllegalArgumentException e) {
            return MIDNIGHT;
        }
    }

    void save() {
        PREFERENCES.put("theme", name());
    }

    /** Puts the common style and this theme on a scene or dialog. */
    void applyTo(ObservableList<String> stylesheets) {
        stylesheets.setAll(resource("/ui/style.css"), resource("/ui/themes/" + name().toLowerCase() + ".css"));
    }

    private static String resource(String path) {
        return Theme.class.getResource(path).toExternalForm();
    }

    @Override
    public String toString() {
        return label;
    }
}
