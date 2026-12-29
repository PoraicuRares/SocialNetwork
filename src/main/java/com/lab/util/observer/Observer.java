package com.lab.util.observer;

import com.lab.event.Event;


/** Is told by an {@link Observable} what happened. */
public interface Observer {
    void update(Event event);
}
