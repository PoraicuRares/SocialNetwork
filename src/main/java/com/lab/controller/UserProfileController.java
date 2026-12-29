package com.lab.controller;

import com.lab.domain.Friendship;
import com.lab.domain.FriendshipRequest;
import com.lab.domain.FriendshipRequestStatus;
import com.lab.domain.User;
import com.lab.event.*;
import com.lab.exceptions.RepositoryException;
import com.lab.exceptions.ServiceException;
import com.lab.service.*;
import com.lab.util.observer.Observer;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

/**
 * Controls the window of a logged-in user: the friends on pages, the received requests
 * and the other users, to whom a friendship request can be sent.
 * Reloads itself every time the users, the friendships or the requests change.
 */
public class UserProfileController implements Observer {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    @FXML
    private Label currentUserLabel;
    @FXML
    private TableView<User> friendsTable;
    @FXML
    private TableColumn<User, Long> friendIdColumn;
    @FXML
    private TableColumn<User, String> friendFirstNameColumn;
    @FXML
    private TableColumn<User, String> friendLastNameColumn;
    @FXML
    private TableColumn<User, Integer> friendAgeColumn;
    @FXML
    private TableColumn<User, String> friendEmailColumn;
    @FXML
    private Button previousFriendsButton;
    @FXML
    private Button nextFriendsButton;
    @FXML
    private Label friendsPageLabel;
    @FXML
    private TableView<FriendshipRequest> requestsTable;
    @FXML
    private TableColumn<FriendshipRequest, String> requestFromColumn;
    @FXML
    private TableColumn<FriendshipRequest, String> requestDateColumn;
    @FXML
    private Button approveButton;
    @FXML
    private Button rejectButton;
    @FXML
    private TableView<User> otherUsersTable;
    @FXML
    private TableColumn<User, Long> otherIdColumn;
    @FXML
    private TableColumn<User, String> otherFirstNameColumn;
    @FXML
    private TableColumn<User, String> otherLastNameColumn;
    @FXML
    private TableColumn<User, Integer> otherAgeColumn;
    @FXML
    private TableColumn<User, String> otherEmailColumn;
    @FXML
    private Button sendRequestButton;
    @FXML
    private Label requestsLabel;
    @FXML
    private ChatController chatController;
    @FXML
    private Tab chatTab;

    private final ObservableList<FriendshipRequest> receivedRequests = FXCollections.observableArrayList();
    private final ObservableList<User> otherUsers = FXCollections.observableArrayList();

    private User currentUser;
    private UserService userService;
    private NetworkService networkService;
    private FriendshipService friendshipService;
    private FriendshipRequestService requestService;
    private ReportService reportService;
    private MessageService messageService;

    private TablePaginator<User> friendsPaginator;
    private int pageSize;

    @FXML
    private void initialize() {
        UserColumns.bind(friendIdColumn, friendFirstNameColumn, friendLastNameColumn, friendAgeColumn, friendEmailColumn);

        requestFromColumn.setCellValueFactory(cell -> new SimpleStringProperty(nameOf(cell.getValue().getFromId())));
        requestDateColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDate().format(DATE_FORMAT)));
        requestsTable.setItems(receivedRequests);

        UserColumns.bind(otherIdColumn, otherFirstNameColumn, otherLastNameColumn, otherAgeColumn, otherEmailColumn);
        otherUsersTable.setItems(otherUsers);

        var notAnswerable = Bindings.createBooleanBinding(
                () -> requestsTable.getSelectionModel().getSelectedItem() == null
                        || requestsTable.getSelectionModel().getSelectedItem().getStatus() != FriendshipRequestStatus.PENDING,
                requestsTable.getSelectionModel().selectedItemProperty());
        approveButton.disableProperty().bind(notAnswerable);
        rejectButton.disableProperty().bind(notAnswerable);
        sendRequestButton.disableProperty().bind(otherUsersTable.getSelectionModel().selectedItemProperty().isNull());
    }

    public void setServices(User user, UserService userService, NetworkService networkService,
                            FriendshipService friendshipService, FriendshipRequestService requestService,
                            MessageService messageService, ReportService reportService, int pageSize) {
        this.currentUser = user;
        this.userService = userService;
        this.networkService = networkService;
        this.friendshipService = friendshipService;
        this.requestService = requestService;
        this.reportService = reportService;
        this.messageService = messageService;
        this.pageSize = pageSize;
        userService.addObserver(this);
        friendshipService.addObserver(this);
        requestService.addObserver(this);
        messageService.addObserver(this);
        friendsPaginator = new TablePaginator<>(friendsTable, friendsPageLabel, previousFriendsButton, nextFriendsButton, pageSize,
                (pageNumber, size) -> networkService.findFriendsOnPage(currentUser.getId(), pageNumber, size));
        reload();
        chatController.setServices(user,userService,friendshipService,messageService ,chatTab);
    }

    /**
     * Stops receiving the changes of the services; called when the window is closed.
     */
    public void stopListening() {
        userService.removeObserver(this);
        friendshipService.removeObserver(this);
        requestService.removeObserver(this);
        messageService.removeObserver(this);
    }


    @Override
    public void update(Event event) {
        Platform.runLater(() ->handle(event));
    }

    private void handle(Event event) {
        try{
            switch (event){
                case UserEvent e -> onUserChanged();
                case FriendshipEvent e-> onFriendshipChanged(e.friendship());
                case FriendshipRequestEvent e -> onRequestChanged(e.friendshipRequest());
                case MessageEvent e-> chatController.onMessage(e.message());
            }
        }catch (RepositoryException e){
            MessageAlert.showErrorMessage(getWindow() , "The data cannot be loaded" , e.getMessage());
        }
    }

    private void onUserChanged(){
        if(userService.findOne(currentUser.getId()).isEmpty()){
            ((Stage)getWindow()).close();
        }
        else{
            reload();
        }
    }

    private void onFriendshipChanged(Friendship friendship){
        Long myId =currentUser.getId();
        if(friendship.getId().getLeft().equals(myId) || friendship.getId().getRight().equals(myId)){
            friendsPaginator.reload();
            otherUsers.setAll(findOtherUsers());
            chatController.reloadFriends();
        }

    }

    private void onRequestChanged(FriendshipRequest request){
        if(request.getToId().equals(currentUser.getId())){
            reloadRequests();
        }
    }

    private void reloadRequests(){
        receivedRequests.setAll(requestService.findReceivedRequests(currentUser.getId()));
        requestsLabel.setText("New requests ("  +receivedRequests.size() +")");
    }
    @FXML
    private void onApprove() {
        FriendshipRequest request = requestsTable.getSelectionModel().getSelectedItem();
        try {
            requestService.approve(request.getId(), currentUser.getId());
            MessageAlert.showMessage(getWindow(), "Request approved", "You are now friends with " + nameOf(request.getFromId()));
        } catch (ServiceException | RepositoryException e) {
            MessageAlert.showErrorMessage(getWindow(), "The request could not be approved", e.getMessage());
        }
    }

    @FXML
    private void onReject() {
        FriendshipRequest request = requestsTable.getSelectionModel().getSelectedItem();
        try {
            requestService.reject(request.getId(), currentUser.getId());
            MessageAlert.showMessage(getWindow(), "Request rejected", "You rejected the request from " + nameOf(request.getFromId()));
        } catch (ServiceException | RepositoryException e) {
            MessageAlert.showErrorMessage(getWindow(), "The request could not be rejected", e.getMessage());
        }
    }

    @FXML
    private void onSendRequest() {
        User selected = otherUsersTable.getSelectionModel().getSelectedItem();
        try {
            requestService.sendRequest(currentUser.getId(), selected.getId());
            MessageAlert.showMessage(getWindow(), "Request sent", "You sent a friendship request to " + nameOf(selected.getId()));
        } catch (ServiceException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(getWindow(), "The request could not be sent", e.getMessage());
        }
    }

    @FXML
    private void onOpenReports() {
        Window window = currentUserLabel.getScene().getWindow();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(Views.REORTS));
            Stage reportsWindow = new Stage();
            reportsWindow.setScene(new Scene(loader.load()));
            ReportController reportController = loader.getController();
            reportController.setServices(reportService, currentUser);
            reportsWindow.setTitle("Reports for " + currentUser.getFirstName() + " " + currentUser.getLastName());
            reportsWindow.initOwner(window);
            reportsWindow.show();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(window, "Could not open reports", e.getMessage());
        }
    }

    private void reload() {
        try {
            currentUserLabel.setText("Logged in as " + nameOf(currentUser.getId()));
            friendsPaginator.reload();
            reloadRequests();
            otherUsers.setAll(findOtherUsers());
        } catch (ServiceException | RepositoryException e) {
            MessageAlert.showErrorMessage(getWindow(), "The data of the user cannot be loaded", e.getMessage());
        }
    }

    private List<User> findOtherUsers() {
        Set<Long> friendsId = Set.copyOf(friendshipService.getFriendsId(currentUser.getId()));
        return userService.stream()
                .filter(user -> !user.getId().equals(currentUser.getId()))
                .filter(user -> !friendsId.contains(user.getId()))
                .toList();
    }


    private String nameOf(Long userId) {
        return userService.findOne(userId)
                .map(user -> user.getFirstName() + " " + user.getLastName())
                .orElse("user " + userId);
    }

    private Window getWindow() {
        return currentUserLabel.getScene().getWindow();
    }
}
