package com.lab.event;

import com.lab.domain.User;

/** A user was added, changed or removed. */
public record UserEvent(User user) implements Event {
}
