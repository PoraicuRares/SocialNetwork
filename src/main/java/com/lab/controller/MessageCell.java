package com.lab.controller;

import com.lab.domain.Message;
import javafx.scene.control.ListCell;

import java.time.format.DateTimeFormatter;

/** Shows a message: the sender, the time, the message it answers and the text. */
public class MessageCell extends ListCell<Message> {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd.MM HH:mm");

    @Override
    protected void updateItem(Message item, boolean empty) {
        super.updateItem(item, empty);
        if(empty || item == null){
            setText(null);
            return;
        }
        String reply = item.getReply() == null ? "" : "Re: " + item.getReply().getText() +"\n";
        setText(item.getFrom().getFirstName() + ", " + item.getDate().format(TIME_FORMAT) + "\n"
                + reply + item.getText());
    }
}
