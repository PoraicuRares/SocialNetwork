package com.lab.domain;


import java.time.LocalDateTime;
import java.util.List;

/** A message sent by a user to one or more friends, possibly as a reply to another message. */
public class Message extends Entity<Long>{
    private final User from;
    private final List<User> to;
    private final String text;
    private final LocalDateTime date;
    private final Message reply;

    public Message(Long id ,User from, List<User> to, String text, LocalDateTime date, Message reply) {
        setId(id);
        this.from = from;
        this.to = List.copyOf(to);
        this.text = text;
        this.date = date;
        this.reply = reply;
    }

    public Message(User from, List<User> to, String text, LocalDateTime date, Message reply) {
        this(null ,from , to ,text , date ,reply);
    }

    public User getFrom() {
        return from;
    }

    public List<User> getTo() {
        return to;
    }

    public String getText() {
        return text;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public Message getReply() {
        return reply;
    }
}
