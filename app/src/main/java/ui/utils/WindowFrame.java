package ui.utils;

import javafx.geometry.Rectangle2D;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.WindowEvent;

/**
 * The title bar of the application, in place of the one of Windows. Without the
 * system bar, moving, maximising and resizing have to be done here.
 */
public final class WindowFrame {

    private static final double EDGE = 6;

    private final Stage stage;
    private BorderPane root;
    private final Button maximise = button(Icons.MAXIMISE, "Maximise");
    // where the window was before being maximised; null when it is not
    private Rectangle2D restored;
    private double grabX;
    private double grabY;
    private Cursor resizing = Cursor.DEFAULT;

    private WindowFrame(Stage stage) {
        this.stage = stage;
    }

    /** Puts the content under our own bar. Call before the stage is shown. */
    public static Parent wrap(Stage stage, Parent content) {
        stage.initStyle(StageStyle.UNDECORATED);
        WindowFrame frame = new WindowFrame(stage);
        BorderPane root = new BorderPane(content);
        root.getStyleClass().add("window");
        root.setTop(frame.titleBar());
        frame.root = root;
        root.addEventFilter(MouseEvent.MOUSE_MOVED, frame::showResizeCursor);
        root.addEventFilter(MouseEvent.MOUSE_PRESSED, frame::startResize);
        root.addEventFilter(MouseEvent.MOUSE_DRAGGED, frame::resize);
        return root;
    }

    /** The same kind of bar for a dialog: only a title, by which it can be moved. */
    public static void decorate(Dialog<?> dialog, String title) {
        dialog.initStyle(StageStyle.UNDECORATED);
        dialog.setTitle(title);
        Label label = new Label(title);
        label.getStyleClass().add("window-title");
        HBox bar = new HBox(label);
        bar.getStyleClass().add("window-bar");
        double[] grab = new double[2];
        bar.setOnMousePressed(e -> {
            grab[0] = e.getScreenX() - dialog.getX();
            grab[1] = e.getScreenY() - dialog.getY();
        });
        bar.setOnMouseDragged(e -> {
            dialog.setX(e.getScreenX() - grab[0]);
            dialog.setY(e.getScreenY() - grab[1]);
        });
        dialog.getDialogPane().setHeader(bar);
    }

    private Node titleBar() {
        Label title = new Label(AppInfo.NAME);
        title.getStyleClass().add("window-title");
        Label version = new Label("\u00b7  v" + AppInfo.version());
        version.getStyleClass().add("muted");
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);

        Button minimise = button(Icons.MINIMISE, "Minimise");
        minimise.setOnAction(e -> stage.setIconified(true));
        maximise.setOnAction(e -> toggleMaximised());
        Button close = button(Icons.CLOSE, "Close");
        close.getStyleClass().add("close");
        // the same request as Alt+F4, so that the application decides what closing does
        close.setOnAction(e -> stage.fireEvent(new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST)));

        HBox bar = new HBox(Logo.of(22), title, version, gap, minimise, maximise, close);
        bar.getStyleClass().add("main");
        bar.getStyleClass().add("window-bar");
        bar.setOnMousePressed(e -> {
            grabX = e.getScreenX() - stage.getX();
            grabY = e.getScreenY() - stage.getY();
        });
        bar.setOnMouseDragged(e -> {
            if (resizing != Cursor.DEFAULT || e.getButton() != MouseButton.PRIMARY) {
                return;
            }
            if (restored != null) {
                // dragging a maximised window brings it back under the mouse
                double share = grabX / stage.getWidth();
                toggleMaximised();
                grabX = stage.getWidth() * share;
            }
            stage.setX(e.getScreenX() - grabX);
            stage.setY(e.getScreenY() - grabY);
        });
        // dropping it at the top of the screen maximises, as in Windows
        bar.setOnMouseReleased(e -> {
            if (restored == null && !e.isStillSincePress() && e.getScreenY() <= screen().getMinY() + 1) {
                toggleMaximised();
            }
        });
        bar.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && e.getButton() == MouseButton.PRIMARY) {
                toggleMaximised();
            }
        });
        return bar;
    }

    // setMaximized would cover the task bar, so the window takes the free area itself
    private void toggleMaximised() {
        Rectangle2D target;
        if (restored == null) {
            target = screen();
            restored = new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight());
        } else {
            target = restored;
            restored = null;
        }
        if (restored == null) {
            root.getStyleClass().remove("maximised");
        } else {
            root.getStyleClass().add("maximised");
        }
        stage.setX(target.getMinX());
        stage.setY(target.getMinY());
        stage.setWidth(target.getWidth());
        stage.setHeight(target.getHeight());
        maximise.setGraphic(Icons.of(restored == null ? Icons.MAXIMISE : Icons.RESTORE));
    }

    private Rectangle2D screen() {
        return Screen.getScreensForRectangle(stage.getX() + stage.getWidth() / 2, stage.getY() + 10, 1, 1)
                .stream().findFirst().orElse(Screen.getPrimary()).getVisualBounds();
    }

    private void showResizeCursor(MouseEvent e) {
        boolean left = e.getSceneX() < EDGE;
        boolean right = e.getSceneX() > stage.getScene().getWidth() - EDGE;
        boolean top = e.getSceneY() < EDGE;
        boolean bottom = e.getSceneY() > stage.getScene().getHeight() - EDGE;
        if (restored != null) {
            resizing = Cursor.DEFAULT;
        } else if (top) {
            resizing = left ? Cursor.NW_RESIZE : right ? Cursor.NE_RESIZE : Cursor.N_RESIZE;
        } else if (bottom) {
            resizing = left ? Cursor.SW_RESIZE : right ? Cursor.SE_RESIZE : Cursor.S_RESIZE;
        } else {
            resizing = left ? Cursor.W_RESIZE : right ? Cursor.E_RESIZE : Cursor.DEFAULT;
        }
        stage.getScene().setCursor(resizing);
    }

    private void startResize(MouseEvent e) {
        if (resizing != Cursor.DEFAULT) {
            e.consume(); // the click was on the edge, not on what is under it
        }
    }

    private void resize(MouseEvent e) {
        if (resizing == Cursor.DEFAULT) {
            return;
        }
        String edges = resizing.toString().replace("_RESIZE", "");
        if (edges.contains("E")) {
            stage.setWidth(Math.max(stage.getMinWidth(), e.getScreenX() - stage.getX()));
        }
        if (edges.contains("S")) {
            stage.setHeight(Math.max(stage.getMinHeight(), e.getScreenY() - stage.getY()));
        }
        if (edges.contains("W")) {
            double width = Math.max(stage.getMinWidth(), stage.getX() + stage.getWidth() - e.getScreenX());
            stage.setX(stage.getX() + stage.getWidth() - width);
            stage.setWidth(width);
        }
        if (edges.contains("N")) {
            double height = Math.max(stage.getMinHeight(), stage.getY() + stage.getHeight() - e.getScreenY());
            stage.setY(stage.getY() + stage.getHeight() - height);
            stage.setHeight(height);
        }
        e.consume();
    }

    private static Button button(String icon, String name) {
        Button button = new Button(null, Icons.of(icon));
        button.getStyleClass().add("window-button");
        button.setAccessibleText(name);
        button.setFocusTraversable(false);
        return button;
    }
}
