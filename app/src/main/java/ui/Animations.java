package ui;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.control.ProgressBar;
import javafx.util.Duration;

/** The small animations of the interface. */
final class Animations {

    private static final Duration SHORT = Duration.millis(140);
    private static final Duration MEDIUM = Duration.millis(280);

    private Animations() {
    }

    static void fadeIn(Node node, int delayMillis) {
        FadeTransition fade = new FadeTransition(MEDIUM, node);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setDelay(Duration.millis(delayMillis));
        fade.play();
    }

    /** Fades in while moving up; position makes the cards arrive one after the other. */
    static void slideIn(Node node, int position) {
        Duration delay = Duration.millis(Math.min(position, 12) * 45);
        node.setOpacity(0);

        FadeTransition fade = new FadeTransition(MEDIUM, node);
        fade.setToValue(1);
        TranslateTransition move = new TranslateTransition(MEDIUM, node);
        move.setFromY(18);
        move.setToY(0);
        move.setInterpolator(Interpolator.EASE_OUT);

        ParallelTransition both = new ParallelTransition(fade, move);
        both.setDelay(delay);
        both.play();
    }

    static void slideFromRight(Node node) {
        fadeIn(node, 0);
        TranslateTransition move = new TranslateTransition(MEDIUM, node);
        move.setFromX(40);
        move.setToX(0);
        move.setInterpolator(Interpolator.EASE_OUT);
        move.play();
    }

    static void liftOnHover(Node node) {
        ScaleTransition scale = new ScaleTransition(SHORT, node);
        node.hoverProperty().addListener((property, before, hover) -> scaleTo(scale, hover ? 1.05 : 1));
        node.pressedProperty().addListener((property, before, pressed) ->
                scaleTo(scale, pressed ? 0.98 : node.isHover() ? 1.05 : 1));
    }

    /** Moves the progress bar smoothly instead of jumping. */
    static void moveTo(ProgressBar bar, double value) {
        if (bar.getProgress() < 0) {
            bar.setProgress(0);
        }
        new Timeline(new KeyFrame(MEDIUM, new KeyValue(bar.progressProperty(), value, Interpolator.EASE_BOTH)))
                .play();
    }

    private static void scaleTo(ScaleTransition scale, double size) {
        scale.stop();
        scale.setToX(size);
        scale.setToY(size);
        scale.playFromStart();
    }
}
