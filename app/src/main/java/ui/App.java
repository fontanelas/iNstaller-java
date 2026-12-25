package ui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/** Opens the main window. */
public class App extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/ui/main.fxml"));
        Parent root = loader.load();
        MainView view = loader.getController();
        // create your controller here and give it the view

        Scene scene = new Scene(root, 1120, 700);
        Theme.saved().applyTo(scene.getStylesheets());
        stage.setTitle("iNstaller");
        stage.setMinWidth(900);
        stage.setMinHeight(620);
        stage.setScene(scene);
        stage.show();
        root.requestFocus(); // otherwise the first button starts with the focus border
    }
}
