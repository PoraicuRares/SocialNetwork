package com.lab.dto;

import com.lab.domain.FriendshipRequestStatus;

/**
 * The number of friendship requests that have a given status.
 *
 * @param status the status of the requests
 * @param count  how many requests have this status
 */
public record StatusCount(FriendshipRequestStatus status , long count) {
}
