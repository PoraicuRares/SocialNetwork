package com.lab.controller;

import com.lab.domain.User;
import com.lab.exceptions.RepositoryException;
import com.lab.exceptions.ServiceException;
import com.lab.service.*;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.IOException;

/** Controls the login window, which stays open so that several users can log in one after another. */
public class LoginController {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;

    private UserService userService;
    private NetworkService networkService;
    private FriendshipService friendshipService;
    private FriendshipRequestService requestService;
    private ReportService reportService;
    private MessageService messageService;
    private int pageSize;


    public void setServices(UserService userService , NetworkService networkService ,FriendshipService friendshipService,
                            FriendshipRequestService requestService , ReportService reportService,MessageService messageService, int pageSize){
        this.userService = userService;
        this.networkService = networkService;
        this.friendshipService = friendshipService;
        this.requestService = requestService;
        this.reportService = reportService;
        this.messageService=messageService;
        this.pageSize = pageSize;
    }

    @FXML
    private void onLogin(){
        try{
            User user = userService.login(usernameField.getText().trim() , passwordField.getText());
            openProfile(user);
            usernameField.clear();
            passwordField.clear();
        }catch (ServiceException | RepositoryException e){
            MessageAlert.showErrorMessage(getWindow() , "Login failed" , e.getMessage());
        } catch (IOException e) {
            MessageAlert.showErrorMessage(getWindow(),"The window cannot be opened" , e.getMessage());
        }
    }

    @FXML
    private void onRegister()   {
        try{
            FXMLLoader loader = new FXMLLoader(getClass().getResource(Views.USER_FORM));
            Stage stage = createStage(loader , "Register");
            UserFormController controller = loader.getController();
            controller.setService(userService,null);
            stage.initOwner(getWindow());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.show();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(getWindow() , "The window cannot be opened" , e.getMessage());
        }
    }

    @FXML
    private void onManageUsers(){
        try{
            FXMLLoader loader = new FXMLLoader(getClass().getResource(Views.MAIN));
            Stage stage = createStage(loader, "Manage users");
            UserController controller = loader.getController();
            controller.setServices(userService,networkService, pageSize);
            stage.setOnHidden(event-> controller.stopListening());
            stage.show();
        }catch (IOException e) {
            MessageAlert.showErrorMessage(getWindow() , "The window cannot be opened" , e.getMessage());
        }
    }

    private void openProfile(User user) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(Views.USER_PROFILE));
        Stage stage = createStage(loader, user.getFirstName() + " " + user.getLastName());
        UserProfileController controller = loader.getController();
        controller.setServices(user ,userService,networkService,friendshipService,requestService,messageService,reportService,pageSize);
        stage.setOnHidden(event->controller.stopListening());
        stage.show();
    }

    private Stage createStage(FXMLLoader loader , String title) throws IOException {
        Stage stage = new Stage();
        stage.setScene(new Scene(loader.load()));
        stage.setTitle(title);
        return stage;
    }

    private Window getWindow(){
        return usernameField.getScene().getWindow();
    }
}
