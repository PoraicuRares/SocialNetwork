package com.lab.event;

import com.lab.domain.FriendshipRequest;

/** A friendship request was sent or answered. */
public record FriendshipRequestEvent(FriendshipRequest friendshipRequest) implements Event{
}
