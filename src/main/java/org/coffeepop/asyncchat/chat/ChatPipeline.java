package org.coffeepop.asyncchat.chat;

import java.util.List;

public final class ChatPipeline {
    private final List<ChatProcessor> processors;

    public ChatPipeline(List<ChatProcessor> processors) {
        this.processors = List.copyOf(processors);
    }

    public ChatContext process(ChatContext context) {
        ChatContext current = context;
        for (ChatProcessor processor : processors) {
            if (current.cancelled()) {
                break;
            }
            try {
                current = processor.process(current);
            } catch (Exception e) {
                current = context.withCancelled(true);
                break;
            }
            if (current == null) {
                current = context.withCancelled(true);
                break;
            }
        }
        return current;
    }
}