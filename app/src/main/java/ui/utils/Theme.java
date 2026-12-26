package ui.utils;

/** Colour themes. Each one is a small CSS file in ui/themes. */
public enum Theme {

    GRAPHITE("Graphite"),
    MIDNIGHT("Midnight"),
    MOCHA("Mocha"),
    MIAMI("Miami"),
    SNOW("Snow"),
    MINT("Mint"),
    LAVENDER("Lavender");

    private final String label;

    Theme(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
