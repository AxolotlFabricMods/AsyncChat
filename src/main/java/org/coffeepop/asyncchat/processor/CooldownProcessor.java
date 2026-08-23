package org.coffeepop.asyncchat.processor;

import org.coffeepop.asyncchat.chat.ChatContext;
import org.coffeepop.asyncchat.chat.ChatProcessor;
import org.coffeepop.asyncchat.config.AsyncChatConfig;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CooldownProcessor implements ChatProcessor {
    private final AsyncChatConfig config;
    private final Map<UUID, Long> lastSent = new ConcurrentHashMap<>();

    public CooldownProcessor(AsyncChatConfig config) {
        this.config = config;
    }

    @Override
    public ChatContext process(ChatContext context) {
        if (config.cooldownSeconds <= 0) {
            return context;
        }
        long now = System.currentTimeMillis();
        long minIntervalMs = (long) (config.cooldownSeconds * 1000.0);
        Long previous = lastSent.putIfAbsent(context.senderId(), now);
        if (previous != null) {
            long elapsed = now - previous;
            if (elapsed < minIntervalMs) {
                return context.withCancelled(true);
            }
            lastSent.put(context.senderId(), now);
        }
        return context;
    }
}