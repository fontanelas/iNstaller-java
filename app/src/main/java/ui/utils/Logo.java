package ui.utils;

import javafx.scene.Group;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;

/** The icon of the application drawn as shapes, so that it takes the colour of the theme. */
public final class Logo {

    private static final double GRID = 256;

    private Logo() {
    }

    public static Group of(double size) {
        // the open top of the drive, its front and the arrow going in
        SVGPath lines = path("M104 41H56L13 163 M159 41H206L247 163 "
                + "M22 163H236Q247 163 247 174V220Q247 231 236 231H22Q11 231 11 220V174Q11 163 22 163Z "
                + "M131 14V128 M83 84L131 132L179 84", "logo-lines");
        SVGPath light = path("M193 197a12 12 0 1 0 24 0a12 12 0 1 0 -24 0Z", "logo-light");

        Group drawing = new Group(lines, light);
        drawing.getTransforms().add(new Scale(size / GRID, size / GRID));
        // the outer group takes the scaled size into account in layouts
        return new Group(drawing);
    }

    private static SVGPath path(String content, String styleClass) {
        SVGPath path = new SVGPath();
        path.setContent(content);
        path.getStyleClass().add(styleClass);
        return path;
    }
}
