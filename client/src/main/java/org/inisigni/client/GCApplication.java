package org.inisigni.client;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class GCApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(GCApplication.class.getResource("gc-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load());
        stage.setTitle("GlitchSpeech");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.setOnCloseRequest(Launcher::cycleStop);
        stage.show();
    }
}
