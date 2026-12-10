package com.lab.dto;

import com.lab.domain.User;

/**
 * A user and the number of their friends.
 *
 * @param user        the user
 * @param friendCount how many friends the user has
 */
public record UserStat(User user, long friendCount) {
}
