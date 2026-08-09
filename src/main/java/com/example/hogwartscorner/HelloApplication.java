package com.example.hogwartscorner;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;

public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("views/splash1.fxml"));
        Scene scene = new Scene(fxmlLoader.load());
        stage.setTitle("Hogwarts Corner");
        stage.setScene(scene);
        stage.getIcons().add(new Image(HelloApplication.class.getResource("images/icon1.png").toExternalForm()));
        stage.show();
        PauseTransition pause = new PauseTransition(Duration.seconds(2.6));
        pause.setOnFinished(event -> {
            try {
                FXMLLoader login =new FXMLLoader(HelloApplication.class.getResource("views/login.fxml"));
                Scene log =new Scene(login.load());
                stage.setScene(log);

            }
            catch (Exception e)
            {
                e.printStackTrace();
            }
        });
        pause.play();
    }
}
