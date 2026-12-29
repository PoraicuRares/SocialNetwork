package com.lab.event;

import com.lab.domain.Friendship;


/** A friendship was created or removed. */
public record FriendshipEvent(Friendship friendship) implements Event {
}
