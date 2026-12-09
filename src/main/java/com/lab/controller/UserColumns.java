package com.lab.controller;

import com.lab.domain.User;
import javafx.scene.control.TableColumn;
import javafx.scene.control.cell.PropertyValueFactory;


/**
 * Fills the id, first name , last name, age and email columns of the tables that show users.
 */
public final class UserColumns {
    private UserColumns() {

    }

    public static void bind(TableColumn<User, Long> idColumn,
                            TableColumn<User, String> firstNameColumn,
                            TableColumn<User, String> lastNameColumn,
                            TableColumn<User, Integer> ageColumn,
                            TableColumn<User, String> emailColumn) {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        firstNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        lastNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        ageColumn.setCellValueFactory(new PropertyValueFactory<>("age"));
        emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
    }
}
