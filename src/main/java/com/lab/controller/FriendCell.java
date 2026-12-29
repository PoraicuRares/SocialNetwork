package com.lab.controller;

import com.lab.domain.User;
import javafx.scene.control.ListCell;

import java.util.Map;


/** Shows a friend in the chat. */
public class FriendCell extends ListCell<User> {
    private final Map<Long , Integer> unread;


    public FriendCell(Map<Long, Integer> unread) {
        this.unread = unread;
    }

    @Override
    protected void updateItem(User item, boolean empty) {
        super.updateItem(item, empty);
        if(empty || item == null){
            setText(null);
            return;
        }
        int count = unread.getOrDefault(item.getId(),0);
        setText(item.getFirstName() + " " + item.getLastName() + (count == 0 ? "" : " (" + count + ")"));
    }
}
