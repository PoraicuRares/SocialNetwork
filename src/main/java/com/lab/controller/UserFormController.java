package com.lab.controller;

import com.lab.domain.User;
import com.lab.exceptions.RepositoryException;
import com.lab.exceptions.ServiceException;
import com.lab.exceptions.ValidationException;
import com.lab.service.UserService;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.util.List;

/**
 * Controls the form used both for adding a user (no user given) and for changing an existing one.
 */
public class UserFormController {
    @FXML
    private TextField firstNameField;
    @FXML
    private TextField lastNameField;
    @FXML
    private DatePicker birthDatePicker;
    @FXML
    private TextField emailField;
    @FXML
    private TextField usernameField;
    @FXML
    private Label passwordLabel;
    @FXML
    private TextField passwordField;
    @FXML
    private Label confirmLabel;
    @FXML
    private TextField confirmField;

    private UserService userService;
    private User user;

    public void setService(UserService userService, User user) {
        this.userService = userService;
        this.user = user;
        if (user != null) {
            firstNameField.setText(user.getFirstName());
            lastNameField.setText(user.getLastName());
            birthDatePicker.setValue(user.getBirthDate());
            emailField.setText(user.getEmail());
            usernameField.setText(user.getUsername());
            List.of(passwordLabel , passwordField , confirmLabel,confirmField).forEach(node->{
                node.setVisible(false);
                node.setManaged(false);
            });
        }
    }

    @FXML
    private void onSave() {
        String firstName = firstNameField.getText().trim();
        String lastName = lastNameField.getText().trim();
        String email = emailField.getText().trim();
        String username = usernameField.getText().trim();
        LocalDate birthDate = birthDatePicker.getValue();
        try {
            if (user == null) {
                if(!passwordField.getText().equals(confirmField.getText()))
                    throw new ValidationException("The passwords do not match");
                userService.register(new User(firstName, lastName, birthDate, email , username)  ,passwordField.getText());
                MessageAlert.showMessage(getWindow(), "Account created", "You can now log in as" + username);
            } else {
                userService.update(new User(user.getId(), firstName, lastName, birthDate, email,username , user.getPasswordHash()));
                MessageAlert.showMessage(getWindow(), "User updated", "The user with id " + user.getId() + " was updated");
            }
            getWindow().close();
        } catch (ValidationException e) {
            MessageAlert.showErrorMessage(getWindow(), "Invalid user", e.getMessage());
        } catch (ServiceException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(getWindow(), "The user could not be saved", e.getMessage());
        }

    }

    @FXML
    private void onCancel() {
        getWindow().close();
    }

    private Stage getWindow() {
        return (Stage) firstNameField.getScene().getWindow();
    }
}
