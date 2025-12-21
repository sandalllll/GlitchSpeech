package org.inisigni.client;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.WindowEvent;

public class Launcher{
    public static void main(String[] args) {
        Application.launch(GCApplication.class, args);
    }
    public static void cycleStop(WindowEvent windowEvent)
    {
        Platform.exit();
    }
}

