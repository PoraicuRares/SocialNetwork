package com.lab.validator;

import com.lab.domain.User;
import com.lab.exceptions.ValidationException;

import java.time.LocalDate;

/**
 * Validator implementation for User entities
 * Ensures that the user's ID is valid and that the names are properly formatted
 */
public class UserValidator implements Validator<User> {
    @Override
    public void validate(User entity) throws ValidationException {
        StringBuilder errors = new StringBuilder();
        if (entity.getId() != null && entity.getId() <= 0) errors.append("Id must be greater than zero\n");

        if (entity.getFirstName() == null) errors.append("First name must not be null\n");
        else if (entity.getFirstName().isBlank()) errors.append("First name must not be blank\n");
        else if (Character.isLowerCase(entity.getFirstName().charAt(0)))
            errors.append("First name must start with uppercase\n");

        if (entity.getLastName() == null) errors.append("Last name must not be null\n");
        else if (entity.getLastName().isBlank()) errors.append("Last name must not be blank\n");
        else if (Character.isLowerCase(entity.getLastName().charAt(0)))
            errors.append("Last name must start with uppercase\n");

        if (entity.getBirthDate() == null) errors.append("Birth date must not be null\n");
        else if (entity.getBirthDate().isAfter(LocalDate.now()))
            errors.append("Birth date must not be in the future\n");

        if (entity.getEmail() == null) errors.append("Email must not be null\n");
        else if (entity.getEmail().isBlank()) errors.append("Email must not be blank\n");
        else if (!entity.getEmail().contains("@")) errors.append("Email must contain '@'\n");

        if(entity.getUsername() == null || entity.getUsername().isBlank()) errors.append("Username must not be blank\n");
        if (!errors.isEmpty()) {
            throw new ValidationException(errors.toString());
        }
    }
}
