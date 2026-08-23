package org.coffeepop.asyncchat.core;

import net.minecraft.server.MinecraftServer;
import org.coffeepop.asyncchat.chat.ChatContext;
import org.coffeepop.asyncchat.chat.ChatPipeline;
import org.coffeepop.asyncchat.config.AsyncChatConfig;
import org.coffeepop.asyncchat.dispatcher.ServerBroadcaster;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Executes the normal chat pipeline off the Minecraft main thread.
 */
public final class ChatExecutor {
    private static final Logger LOGGER = LoggerFactory.getLogger("AsyncChat/Executor");

    private final AsyncChatConfig config;
    private final ChatPipeline pipeline;
    private final ServerBroadcaster broadcaster;
    private final ThreadPoolExecutor executor;

    public ChatExecutor(AsyncChatConfig config, ChatPipeline pipeline, ServerBroadcaster broadcaster) {
        this.config = config;
        this.pipeline = pipeline;
        this.broadcaster = broadcaster;
        int threads = Math.max(1, config.normalThreads);
        int queueSize = Math.max(1, config.normalQueueSize);
        this.executor = new ThreadPoolExecutor(
                threads, threads, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(queueSize),
                r -> {
                    Thread t = new Thread(r, "AsyncChat-Normal-" + r.hashCode());
                    t.setDaemon(true);
                    return t;
                },
                new ThreadPoolExecutor.DiscardPolicy()
        );
    }

    public void submit(ChatContext context, MinecraftServer server) {
        if (!config.enabled) return;
        try {
            executor.execute(() -> {
                try {
                    ChatContext result = pipeline.process(context);
                    if (config.logChat && !result.cancelled()) {
                        LOGGER.info("[Chat] {}: {}", result.senderName(), result.processedMessage());
                    }
                    broadcaster.broadcast(result, server);
                } catch (Throwable t) {
                    LOGGER.error("AsyncChat normal pipeline failed for {}: {}", context.senderName(), context.rawMessage(), t);
                }
            });
        } catch (RejectedExecutionException e) {
            LOGGER.warn("AsyncChat normal queue is full; dropping message from {}", context.senderName());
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