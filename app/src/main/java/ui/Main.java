package ui;

import javafx.application.Application;

/** Entry point. Separate from App so that JavaFX also starts from the classpath. */
public class Main {

    public static void main(String[] args) {
        // smooth text in greys instead of the Windows colour fringes
        System.setProperty("prism.lcdtext", "false");
        Application.launch(App.class, args);
    }
}
