package ui.utils;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ToggleButton;
import javafx.util.Duration;
import ui.manager.AudioManager;

/** The small animations of the interface. They all answer something that happened. */
public final class Animations {

    private static final Duration SHORT = Duration.millis(180);
    private static final Duration MEDIUM = Duration.millis(420);
    private static final Duration LIFT = Duration.millis(380);

    // goes a little past the target and comes back
    private static final Interpolator BOUNCE = new Interpolator() {
        @Override
        protected double curve(double time) {
            double t = time - 1;
            return 1 + t * t * (3.2 * t + 2.2);
        }
    };

    private Animations() {
    }

    public static void fadeIn(Node node, int delayMillis) {
        FadeTransition fade = new FadeTransition(MEDIUM, node);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setDelay(Duration.millis(delayMillis));
        fade.play();
    }

    /** Brings the newly chosen game into the showcase. */
    public static void reveal(Node node) {
        fadeIn(node, 0);
        TranslateTransition move = new TranslateTransition(MEDIUM, node);
        move.setFromX(-28);
        move.setToX(0);
        move.setInterpolator(Interpolator.EASE_OUT);
        move.play();
    }

    /** A game is pulled up from the shelf while selected or under the mouse, with a small bounce. */
    public static void liftWhenActive(ToggleButton card) {
        Node cover = card.getGraphic();
        TranslateTransition move = new TranslateTransition(LIFT, cover);
        ScaleTransition grow = new ScaleTransition(LIFT, cover);
        move.setInterpolator(BOUNCE);
        grow.setInterpolator(BOUNCE);
        Runnable settle = () -> {
            boolean selected = card.isSelected();
            boolean hover = card.isHover();
            move.stop();
            move.setToY(selected ? -18 : hover ? -10 : 0);
            move.playFromStart();
            grow.stop();
            grow.setToX(selected ? 1.07 : hover ? 1.04 : 1);
            grow.setToY(selected ? 1.07 : hover ? 1.04 : 1);
            grow.playFromStart();
        };
        card.hoverProperty().addListener((property, before, after) -> {
            settle.run();
            if (after) {
                AudioManager.play(Sound.HOVER);
            }
        });
        card.selectedProperty().addListener((property, before, after) -> settle.run());
        // the first game is selected before it is on screen, so it is pulled up once it gets there
        card.sceneProperty().addListener((property, before, scene) -> {
            if (scene != null) {
                settle.run();
            }
        });
    }

    /** Every button under this node grows a little under the mouse and sinks when pressed. */
    public static void animateButtons(Parent root) {
        root.applyCss();
        for (Node node : root.lookupAll(".button")) {
            animateButton(node);
        }
    }

    public static void animateButton(Node button) {
        ScaleTransition scale = new ScaleTransition(SHORT, button);
        Runnable settle = () -> {
            double size = button.isPressed() ? 0.96 : button.isHover() ? 1.05 : 1;
            scale.stop();
            scale.setToX(size);
            scale.setToY(size);
            scale.playFromStart();
        };
        button.hoverProperty().addListener((property, before, after) -> {
            settle.run();
            if (after && !button.isDisabled()) {
                AudioManager.play(Sound.HOVER);
            }
        });
        button.pressedProperty().addListener((property, before, after) -> {
            settle.run();
            if (after) {
                AudioManager.play(Sound.SELECT);
            }
        });
    }

    /** Moves the progress bar smoothly instead of jumping. */
    public static void moveTo(ProgressBar bar, double value) {
        if (bar.getProgress() < 0) {
            bar.setProgress(0);
        }
        new Timeline(new KeyFrame(SHORT, new KeyValue(bar.progressProperty(), value, Interpolator.EASE_BOTH)))
                .play();
    }
}
