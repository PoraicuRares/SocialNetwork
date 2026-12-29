package com.lab.event;

import com.lab.domain.Message;

/** A message was sent. */
public record MessageEvent(Message message) implements Event {
}
