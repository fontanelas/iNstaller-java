package ui;

import javafx.application.Application;

/** Entry point. Separate from App so that JavaFX also starts from the classpath. */
public class Main {

    public static void main(String[] args) {
        Application.launch(App.class, args);
    }
}
