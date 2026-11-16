package com.example.language_app.utils;

/**
 * One message of the reading assistant conversation.
 */
public class ChatMessage {

    public enum Role {
        USER,
        AI
    }

    public final Role role;
    public String text;

    public ChatMessage(Role role, String text) {
        this.role = role;
        this.text = text;
    }
}
