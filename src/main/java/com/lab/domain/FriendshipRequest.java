package com.lab.domain;

import java.time.LocalDateTime;

/**
 * A request sent by one user to another to become friends.
 * It starts as {@link FriendshipRequestStatus#PENDING} and is answered once, only by the invited user.
 */
public class FriendshipRequest extends Entity<Long> {
    private final Long fromId;
    private final Long toId;
    private FriendshipRequestStatus status;
    private LocalDateTime date;

    public FriendshipRequest(Long fromId, Long toId) {
        this.fromId = fromId;
        this.toId = toId;
        this.status = FriendshipRequestStatus.PENDING;
        this.date = LocalDateTime.now();
    }

    public FriendshipRequest(Long id, Long fromId, Long toId, FriendshipRequestStatus status, LocalDateTime date) {
        super.setId(id);
        this.fromId = fromId;
        this.toId = toId;
        this.status = status;
        this.date = date;
    }

    public Long getFromId() {
        return fromId;
    }

    public Long getToId() {
        return toId;
    }

    public FriendshipRequestStatus getStatus() {
        return status;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public void setStatus(FriendshipRequestStatus status) {
        this.status = status;
    }

    public void setDate(LocalDateTime date) {
        this.date = date;
    }
}
