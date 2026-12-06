package com.lab.domain;

/**
 * The state of a friendship request: waiting for an answer, or answered by the invited user.
 */
public enum FriendshipRequestStatus {
    PENDING,
    APPROVED,
    REJECTED
}
