package com.lab.event;

/** Something that happened in the network and is announced to the observers. */
public sealed interface Event permits UserEvent , FriendshipEvent , FriendshipRequestEvent , MessageEvent {
}
