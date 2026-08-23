package org.coffeepop.asyncchat.chat;

public interface ChatProcessor {
    /**
     * Processes a chat context. Implementations must be thread-safe and must not touch Minecraft
     * objects that are only safe on the main thread.
     */
    ChatContext process(ChatContext context) throws Exception;
}