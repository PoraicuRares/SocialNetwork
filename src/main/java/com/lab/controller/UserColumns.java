package com.lab.controller;

import com.lab.domain.User;
import javafx.scene.control.TableColumn;
import javafx.scene.control.cell.PropertyValueFactory;

/**
 * Fills the id, first name and last name columns of the tables that show users.
 */
public final class UserColumns {
    private UserColumns() {

    }

    public static void bind(TableColumn<User, Long> idColumn,
                            TableColumn<User, String> firstNameColumn,
                            TableColumn<User, String> lastNameColumn) {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        firstNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        lastNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));
    }
}
