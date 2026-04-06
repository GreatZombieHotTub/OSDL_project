package com.osdl.hotel;

import java.io.IOException;
import java.util.Objects;

import com.osdl.hotel.service.HotelRepository;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class HotelApp extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        HotelRepository.getInstance().init();

        Parent root = FXMLLoader.load(Objects.requireNonNull(
                getClass().getResource("/fxml/login.fxml")));
        Scene scene = new Scene(root, 400, 700);
        stage.setTitle("OSDL Hotel — Login");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
