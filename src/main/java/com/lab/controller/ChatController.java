package com.lab.controller;


import com.lab.domain.Message;
import com.lab.domain.User;
import com.lab.exceptions.RepositoryException;
import com.lab.exceptions.ServiceException;
import com.lab.service.FriendshipService;
import com.lab.service.MessageService;
import com.lab.service.UserService;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Window;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Controls the chat of a logged-in user. */
public class ChatController {

    @FXML
    public Label replyLabel;
    @FXML
    public HBox replyBox;
    @FXML
    private ListView<User> friendsList;
    @FXML
    private ListView<Message> messagesList;
    @FXML
    private Label titleLabel;
    @FXML
    private TextField messageField;

    private final ObservableList<User> friends = FXCollections.observableArrayList();
    private final ObservableList<Message> messages = FXCollections.observableArrayList();
    private User currentUser;
    private MessageService messageService;
    private UserService userService;
    private FriendshipService friendshipService;
    private final Map<Long ,Integer> unread  = new HashMap<>();
    private Tab chatTab;


    @FXML
    private void initialize(){
        friendsList.setItems(friends);
        friendsList.setCellFactory(list -> new FriendCell(unread));

        messagesList.setItems(messages);
        messagesList.setCellFactory(list-> new MessageCell());
        messagesList.getSelectionModel().selectedItemProperty()
                .addListener((observable , oldMessage ,newMessage) -> showReply());
        showReply();
        friendsList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        friendsList.getSelectionModel().getSelectedItems()
                .addListener((ListChangeListener<User>) change -> openConversation());
    }

    public void setServices(User currentUser , UserService userService , FriendshipService friendshipService , MessageService messageService ,Tab chatTab){
        this.currentUser = currentUser;
        this.userService =userService;
        this.friendshipService = friendshipService;
        this.messageService= messageService;
        this.chatTab = chatTab;
        reloadFriends();
        chatTab.setOnSelectionChanged(event -> markAsOpen());
    }

    private void openConversation(){
        messages.clear();
        titleLabel.setText(selectedFriends().isEmpty() ? "Choose a friend"
                : selectedFriends().stream()
                  .map(friend -> friend.getFirstName() + " " + friend.getLastName())
                  .collect(Collectors.joining(", " ,"To: " , "")));
        User friend = openFriend();
        if(friend!=null){
            messages.setAll(messageService.findConversation(currentUser.getId(),   friend.getId()));
            markAsOpen();
        }
    }

    @FXML
    private void onSend(){
        List<User> recipients = selectedFriends();
        List<Long> toIds = recipients.stream().map(User::getId).toList();
        Message reply = selectedReply();
        messageService.sendAsync(currentUser.getId(), toIds, messageField.getText(),
                reply==null ? null :reply.getId())
                .thenAccept(sent-> Platform.runLater(() -> onSent(sent ,recipients)))
                .exceptionally(error->{
                   Platform.runLater(() -> onSendFailed(error));
                   return null;
                });
        messageField.clear();
        onCancelReply();
    }

    private void onSent(Message sent , List<User> recipients){
        if(recipients.equals(selectedFriends())){
            show(sent);
        }
    }

    private void onSendFailed(Throwable error){
        Throwable cause = error.getCause() == null ? null :error.getCause();
        MessageAlert.showErrorMessage(getWindow(),"The message could not be sent" , cause.getMessage());
    }

    private void show(Message message){
        if(messages.stream().noneMatch(other->message.getId().equals(other.getId()))){
            messages.add(message);
            messagesList.scrollTo(message);
        }
    }

    private Window getWindow(){
        return messagesList.getScene().getWindow();
    }

    /**
     * Shows a new message, if it was sent to this user by the friend whose conversation is open
     *
     * @param message the message that was sent
     */
    public void onMessage(Message message){
        boolean forMe = message.getTo().stream()
                .anyMatch(u->u.getId().equals(currentUser.getId()));
        if(!forMe){
            return;
        }
        Long fromId = message.getFrom().getId();
        User friend = openFriend();
        boolean open = friend !=null  && friend.getId().equals(fromId);
        if(open){
            messages.add(message);
            messagesList.scrollTo(message);
        }
        if(!open || !chatTab.isSelected()){
            unread.merge(fromId ,1 ,Integer::sum);
            showUnread();
        }
    }

    private void showUnread(){
        int total = unread.values().stream().mapToInt(Integer::intValue).sum();
        chatTab.setText(total == 0 ? "Chat" : "Chat (" + total + ")");
        friendsList.refresh();
    }

    private void markAsOpen(){
        User friend= openFriend();
        if(friend !=null  && chatTab.isSelected()){
            unread.remove(friend.getId());
            showUnread();
        }
    }

    private Message selectedReply(){
        Message selected = messagesList.getSelectionModel().getSelectedItem();
        if(selected == null || selected.getFrom().getId().equals(currentUser.getId())){
            return null;
        }
        return selected;
    }

    private void showReply(){
        Message reply = selectedReply();
        replyBox.setVisible(reply!=null);
        replyLabel.setText(reply==null ? "" : "Reply to: " + reply.getText());
    }

    @FXML
    private void onCancelReply(){
        messagesList.getSelectionModel().clearSelection();
    }

    private List<User> selectedFriends(){
        return List.copyOf(friendsList.getSelectionModel().getSelectedItems());
    }

    private User openFriend(){
        List<User> selected = selectedFriends();
        return selected.size() == 1 ? selected.get(0) : null;
    }


    public void reloadFriends(){
        Set<Long> ids = friendshipService.getFriendsId(currentUser.getId());
        friends.removeIf(friend -> !ids.contains(friend.getId()));
        ids.stream()
                .filter(id -> friends.stream().noneMatch(friend-> friend.getId().equals(id)))
                .flatMap(id->userService.findOne(id).stream())
                .forEach(friends::add);
    }
}
