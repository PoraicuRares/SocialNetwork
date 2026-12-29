package com.lab.service;

import com.lab.domain.Message;
import com.lab.domain.User;
import com.lab.event.MessageEvent;
import com.lab.exceptions.ServiceException;
import com.lab.repository.MessageRepository;
import com.lab.util.observer.AbstractObservable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/** Sends messages between friends and finds their conversations. */
public class MessageService extends AbstractObservable {
    private final MessageRepository messageRepository;
    private final UserService userService;
    private final FriendshipService friendshipService;
    private final ExecutorService executor;

    public MessageService(MessageRepository messageRepository, UserService userService, FriendshipService friendshipService, ExecutorService executor) {
        this.messageRepository = messageRepository;
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.executor = executor;
    }

    /**
     * Sends a message to one or more friends
     *
     * @param fromId    the id of the sender
     * @param toIds     the ids of the recipients
     * @param text      the text of the message
     * @param replyToId the id of the message it answers, or null for a new message
     * @return the saved message
     * @throws ServiceException if a rule of the network is broken
     */
    public Message send(Long fromId , List<Long> toIds , String text ,Long replyToId){
        if(text == null || text.isBlank()){
            throw new ServiceException("The message must not be empty");
        }
        if(toIds.isEmpty()){
            throw new ServiceException("Choose at least one friend");
        }
        if(!friendshipService.getFriendsId(fromId).containsAll(toIds)){
            throw new ServiceException("You can send messages only to your friends");
        }
        Message reply = replyToId == null ? null : requireReceived(replyToId , fromId);
        List<User> to = toIds.stream().distinct().map(this::requireUser).toList();
        simulateSlowNetwork();
        Message message = new Message(requireUser(fromId),to,text.trim(), LocalDateTime.now(),reply);
        messageRepository.save(message);
        notifyObservers(new MessageEvent(message));
        return message;
    }

    /**
     * Finds the conversation between two users
     *
     * @param firstUserId  the id of one user
     * @param secondUserId the id of the other user
     * @return the messages, oldest first; empty if there are none
     */
    public List<Message> findConversation(Long firstUserId,Long secondUserId){
        return messageRepository.findConversation(firstUserId,secondUserId);
    }

    public CompletableFuture<Message> sendAsync(Long fromId , List<Long> toIds , String text ,Long replyToId){
        return CompletableFuture.supplyAsync(() ->send(fromId, toIds, text, replyToId) , executor);
    }

    private Message requireReceived(Long messageId ,Long userId){
        return messageRepository.findOne(messageId)
                .filter(message -> message.getTo().stream().anyMatch(user->user.getId().equals(userId)))
                .orElseThrow(() -> new ServiceException("You can only reply to a message you recieved"));
    }

    private User requireUser(Long id){
        return userService.findOne(id)
                .orElseThrow(()->new ServiceException("There is no user with id " +id ));
    }

    private void simulateSlowNetwork(){
        try{
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceException("The sending was interrupted");
        }
    }
}
