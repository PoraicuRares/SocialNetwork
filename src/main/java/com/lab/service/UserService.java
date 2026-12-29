package com.lab.service;

import com.lab.domain.User;
import com.lab.event.UserEvent;
import com.lab.exceptions.EmptyListException;
import com.lab.exceptions.RepositoryException;
import com.lab.exceptions.ServiceException;
import com.lab.exceptions.ValidationException;
import com.lab.repository.PagingRepository;
import com.lab.util.PasswordHasher;
import com.lab.util.observer.AbstractObservable;
import com.lab.util.paging.Page;
import com.lab.util.paging.Pageable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Service class responsible for managing user-related operations
 */
public class UserService extends AbstractObservable {
    private final PagingRepository<Long, User> userRepository;

    public  UserService(PagingRepository<Long, User> userRepository) {
        this.userRepository = userRepository;
    }


    public User register(User user ,String password){
        if(password == null  || password.length() < 6){
            throw new ValidationException("The password must have at least 6 characters");
        }
        checkEmailIsFree(user.getEmail() , null);
        checkUsernameIsFree(user.getUsername() , null);
        user.setPasswordHash(PasswordHasher.hash(password));
        userRepository.save(user)
                .ifPresent(existing->{
                    throw new RepositoryException("This user already exists");
                });
        notifyObservers(new UserEvent(user));
        return user;
    }

    public User login(String username , String password){
        String hash = PasswordHasher.hash(password);
        return userRepository.stream()
                .filter(u->u.getUsername().equalsIgnoreCase(username))
                .filter(u->u.getPasswordHash().equals(hash))
                .findFirst()
                .orElseThrow(() -> new ServiceException("Wrong username or password"));
    }

    /**
     * Changes the data of an existing user
     *
     * @param user the user with the new data; its id selects the user to change
     * @return the updated user
     * @throws ValidationException if the new data is invalid
     * @throws ServiceException    if there is no user with the given id
     *                             or the email is already used by another user
     */
    public User update(User user) {
        checkEmailIsFree(user.getEmail(), user.getId());
        checkUsernameIsFree(user.getUsername() , user.getId());
        userRepository.update(user)
                .ifPresent(missing -> {
                    throw new ServiceException("There is no user with id " + missing.getId());
                });
        notifyObservers(new UserEvent(user));
        return user;
    }

    /**
     * Removes a user from the network based on their id
     *
     * @param id the identifier of the user to be removed
     * @return the removed user
     * @throws ServiceException if there is no user with the given id
     */
    public User remove(Long id) {
        User removed = userRepository.delete(id)
                .orElseThrow(() -> new ServiceException("There is no user with id " + id));
        notifyObservers(new UserEvent(removed));
        return removed;
    }

    /**
     * Finds a user by their ID
     *
     * @param id the identifier of the user to search for
     * @return the User if found, or null otherwise
     */
    public Optional<User> findOne(Long id) {
        return userRepository.findOne(id);
    }

    /**
     * Retrieves all users currently registered in the network, sorted by id
     *
     * @return a list containing all users, sorted by id
     * @throws EmptyListException if there are no users in the network
     */
    public List<User> findAll() {
        List<User> users = userRepository.stream()
                .sorted(Comparator.comparing(User::getId))
                .collect(Collectors.toList());
        if (users.isEmpty()) {
            throw new EmptyListException("There are no users added");
        }
        return users;
    }

    /**
     * Retrieves the users that satisfy the given condition.
     * Unlike {@link #findAll()}, it does not throw if the result is empty.
     *
     * @param filter the condition a user must satisfy to be included
     * @return a list with the matching users, possibly empty
     */
    public List<User> findAll(Predicate<User> filter) {
        return userRepository.findAll(filter);
    }

    /**
     * Returns a new stream over all users, for further processing by other services.
     * Unlike {@link #findAll()}, it does not throw if there are no users.
     *
     * @return a new stream of all users, possibly empty; it can be consumed only once
     */
    public Stream<User> stream() {
        return userRepository.stream();
    }

    /**
     * Returns one page of users, sorted by id
     *
     * @param pageNumber the index of the page, starting from 0
     * @param pageSize   the number of users on a page
     * @return the users on the page and the total number of users; an empty page if it is after the last one
     * @throws IllegalArgumentException if {@code pageNumber} is negative or {@code pageSize} is not positive
     * @throws RepositoryException      if the storage cannot be accessed
     */
    public Page<User> findAllOnPage(int pageNumber, int pageSize) {
        if (pageNumber < 0 || pageSize <= 0) {
            throw new IllegalArgumentException("Page number or size invalid");
        }
        return userRepository.findAllOnPage(new Pageable(pageNumber, pageSize));
    }

    private void checkEmailIsFree(String email, Long ownId) {
        if (email == null) {
            return;
        }
        boolean taken = !userRepository.findAll(
                u -> email.equalsIgnoreCase(u.getEmail()) && !u.getId().equals(ownId)
        ).isEmpty();
        if (taken)
            throw new ServiceException("Email " + email + " is already taken");
    }

    private void checkUsernameIsFree(String username , Long ownId){
        if(username == null){
            return;
        }
        boolean taken = !userRepository.findAll(
                u->username.equalsIgnoreCase(u.getUsername()) && !u.getId().equals(ownId)
        ).isEmpty();
        if(taken)
            throw new ServiceException("Username " + username + " is already taken");
    }
}
