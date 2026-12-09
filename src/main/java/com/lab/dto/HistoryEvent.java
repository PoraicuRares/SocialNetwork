package com.lab.dto;

import com.lab.domain.FriendshipRequestStatus;
import com.lab.domain.User;

import java.time.LocalDateTime;

/**
 * One event in the history of a user: a friendship or a friendship request.
 * @param date      the moment of the event
 * @param type      what happened
 * @param otherUser the other user involved in the event
 * @param status    the status of the request, or null for a friendship
 */
public record HistoryEvent(LocalDateTime date , HistoryType type, User otherUser  , FriendshipRequestStatus status) {

}
