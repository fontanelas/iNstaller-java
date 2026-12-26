package ui.utils;

import javafx.scene.shape.SVGPath;

/** Simple line icons on a 16 by 16 grid. Their colour comes from the style sheet. */
public final class Icons {

    public static final String MENU = "M2 4H14 M2 8H14 M2 12H14";
    public static final String NEW_PACK = "M2 2H14V14H2Z M8 5V11 M5 8H11";
    public static final String DOWNLOAD = "M8 2V10 M4.5 7L8 10.5L11.5 7 M3 14H13";
    public static final String INSTALL = "M2 5L8 2L14 5V11L8 14L2 11Z M2 5L8 8L14 5 M8 8V14";
    public static final String PLAY = "M5 3L13 8L5 13Z";
    public static final String MORE = "M3 8H3.1 M8 8H8.1 M13 8H13.1";
    public static final String TRASH = "M3 4H13 M6 4V2H10V4 M4 4L5 14H11L12 4";
    public static final String LIBRARY = "M2 2H7V7H2Z M9 2H14V7H9Z M2 9H7V14H2Z M9 9H14V14H9Z";
    public static final String SHARE = "M8 10V2 M4.5 5L8 1.5L11.5 5 M3 9V14H13V9";
    public static final String SETTINGS = "M2 5H14 M2 11H14 M10 3V7 M6 9V13";
    public static final String EXIT = "M8 2V8 M5 4A5.5 5.5 0 1 0 11 4";
    public static final String COPY = "M5 5H14V14H5Z M11 5V2H2V11H5";
    public static final String STOP = "M4 4H12V12H4Z";

    public static final String MINIMISE = "M3 8H13";
    public static final String MAXIMISE = "M3 3H13V13H3Z";
    public static final String RESTORE = "M3 6H10V13H3Z M6 6V3H13V10H10";
    public static final String CLOSE = "M4 4L12 12 M12 4L4 12";

    public static final String EDIT = "M3 13L4 10L11 3L13 5L6 12Z M9.5 4.5L11.5 6.5";

    private Icons() {
    }

    public static SVGPath of(String path) {
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        icon.getStyleClass().add("icon");
        return icon;
    }
}
