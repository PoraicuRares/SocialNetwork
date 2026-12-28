package com.lab.domain;

import java.time.LocalDate;
import java.time.Period;

/**
 * Represents a user in the social network
 */
public class User extends Entity<Long> {

    private String firstName;
    private String lastName;
    private LocalDate birthDate;
    private String email;
    private String username;
    private String passwordHash;

    public User(Long id ,String firstName, String lastName, LocalDate birthDate, String email, String username, String passwordHash) {
        setId(id);
        this.firstName = firstName;
        this.lastName = lastName;
        this.birthDate = birthDate;
        this.email = email;
        this.username = username;
        this.passwordHash = passwordHash;
    }

    public User(String firstName, String lastName, LocalDate birthDate, String email, String username) {
        this(null , firstName,lastName,birthDate,email,username,null);
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public int getAge() {
        return Period.between(birthDate, LocalDate.now()).getYears();
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    @Override
    public String toString() {
        return "ID : " + getId() + " | first name : " + firstName + " | last name : " + lastName + " | birth date : " + birthDate + " | email : " + email;
    }
}
