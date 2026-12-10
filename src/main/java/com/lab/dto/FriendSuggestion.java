package com.lab.dto;

import com.lab.domain.User;

/**
 * A user suggested as a friend and the number of friends they have in common
 * with the current user
 *
 * @param user          the suggested user
 * @param commonFriends how many friends the suggested user shares with the current user
 */
public record FriendSuggestion(User user, long commonFriends) {
}
