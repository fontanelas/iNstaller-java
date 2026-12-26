package ui.manager;

import javafx.scene.Node;
import ui.utils.Animations;
import ui.utils.Utils;

import java.util.List;

/** Shows one screen at a time, with a fade between them. */
public final class SceneManager {

    private final List<Node> screens;

    public SceneManager(Node... screens) {
        this.screens = List.of(screens);
    }

    public void switchTo(Node screen) {
        if (screen.isVisible()) {
            return;
        }
        screens.forEach(other -> Utils.setVisibleManaged(other, other == screen));
        Animations.fadeIn(screen, 0);
        screen.requestFocus();
    }
}
