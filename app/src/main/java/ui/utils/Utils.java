package ui.utils;

import javafx.scene.Node;

/** Small helpers for the screens. */
public final class Utils {

    private Utils() {
    }

    /** A hidden node also gives up its space. */
    public static void setVisibleManaged(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }
}
