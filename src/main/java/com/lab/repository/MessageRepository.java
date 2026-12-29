package com.lab.repository;

import com.lab.domain.Message;

import java.util.List;
import java.util.Optional;

/**
 * Stores the messages. A sent message never changes, so there is no update operation.
 */
public interface MessageRepository {

    /**
     * Saves a new message with all its recipients and sets the generated id on it
     *
     * @param message the message to save
     * @throws com.lab.exceptions.RepositoryException if the storage cannot be accessed
     */
    void save(Message message);

    /**
     * Finds a message by its id
     *
     * @param id the id of the message
     * @return the message, or an empty {@link Optional} if there is none with this id
     */
    Optional<Message> findOne(Long id);

    /**
     * Finds the messages sent between two users, in both directions
     *
     * @param firstUserId  the id of one user
     * @param secondUserId the id of the other user
     * @return the messages, oldest first; empty if there are none
     */
    List<Message> findConversation(Long firstUserId , Long secondUserId);
}
