package org.inisigni.client;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyEvent;

public class GCController {

    @FXML
    private TextArea chat;

    @FXML
    private TextField inputLine;

    @FXML
    protected void onKeyTyped(KeyEvent keyEvent)
    {
        if (keyEvent.getCharacter().charAt(0) == 13)
        {
            if (chatLast == null) chatLast = chat;
            GetAddWritten(inputLine.getText().trim());
            inputLine.setText("");
            return;
        }
        String tmp;
        if ((tmp = inputLine.getText()).length() > 52)
        {
            int cp = inputLine.getCaretPosition();
            inputLine.setText(tmp.substring(0, 52));
            inputLine.positionCaret(Math.min(cp, 52));
        }
    }


    private static TextArea chatLast;
    public static void SetTextAsync(String s)
    {
        Platform.runLater(() -> {
            if (chatLast == null) return;
            chatLast.setText(s);
        });
    }

    private static String written = "";
    public static synchronized String GetAddWritten(String add)
    {
        if (add == null)
        {
            String tmp = written;
            written = "";
            return tmp;
        }
        written = written + '\n' + add;
        return null;
    }
}
