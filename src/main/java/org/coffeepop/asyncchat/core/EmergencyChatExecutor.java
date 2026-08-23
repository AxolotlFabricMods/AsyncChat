package org.coffeepop.asyncchat.core;

import org.coffeepop.asyncchat.chat.ChatContext;
import org.coffeepop.asyncchat.chat.ChatPipeline;
import org.coffeepop.asyncchat.config.AsyncChatConfig;
import org.coffeepop.asyncchat.dispatcher.EmergencyBroadcaster;
import org.coffeepop.asyncchat.network.PlayerEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Executes the emergency chat pipeline while the main thread is stuck.
 */
public final class EmergencyChatExecutor {
    private static final Logger LOGGER = LoggerFactory.getLogger("AsyncChat/EmergencyExecutor");

    private final AsyncChatConfig config;
    private final ChatPipeline pipeline;
    private final EmergencyBroadcaster broadcaster;
    private final ThreadPoolExecutor executor;

    public EmergencyChatExecutor(AsyncChatConfig config, ChatPipeline pipeline, EmergencyBroadcaster broadcaster) {
        this.config = config;
        this.pipeline = pipeline;
        this.broadcaster = broadcaster;
        int threads = Math.max(1, config.emergencyThreads);
        int queueSize = Math.max(1, config.emergencyQueueSize);
        this.executor = new ThreadPoolExecutor(
                threads, threads, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(queueSize),
                r -> {
                    Thread t = new Thread(r, "AsyncChat-Emergency-" + r.hashCode());
                    t.setDaemon(true);
                    return t;
                },
                new ThreadPoolExecutor.DiscardPolicy()
        );
    }

    public void submit(PlayerEntry sender, String rawMessage) {
        if (!config.enabled) {
            return;
        }
        ChatContext context = ChatContext.emergency(sender.playerId(), sender.playerName(), rawMessage);
        try {
            executor.execute(() -> {
                try {
                    ChatContext result = pipeline.process(context);
                    if (config.logChat && !result.cancelled()) {
                        LOGGER.info("[EmergencyChat] {}: {}", result.senderName(), result.processedMessage());
                    }
                    broadcaster.broadcast(result);
                } catch (Throwable t) {
                    LOGGER.error("AsyncChat emergency pipeline failed for {}: {}", sender.playerName(), rawMessage, t);
                }
            });
        } catch (RejectedExecutionException e) {
            LOGGER.warn("AsyncChat emergency queue is full; dropping message from {}", sender.playerName());
        }
    }

    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(2, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}