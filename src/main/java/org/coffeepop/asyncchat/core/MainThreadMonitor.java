package org.coffeepop.asyncchat.core;

import org.coffeepop.asyncchat.config.AsyncChatConfig;
import org.coffeepop.asyncchat.network.PlayerRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MainThreadMonitor {
    private static final Logger LOGGER = LoggerFactory.getLogger("AsyncChat/Monitor");

    private final AsyncChatConfig config;
    private final PlayerRegistry playerRegistry;
    private volatile long lastTickNanos = System.nanoTime();
    private volatile ChatMode mode = ChatMode.NORMAL;
    private volatile boolean running = false;
    private Thread watchdogThread;

    public MainThreadMonitor(AsyncChatConfig config, PlayerRegistry playerRegistry) {
        this.config = config;
        this.playerRegistry = playerRegistry;
    }

    /** Called on every server tick (main thread). */
    public void onServerTick() {
        lastTickNanos = System.nanoTime();
        if (mode == ChatMode.DEGRADED) {
            mode = ChatMode.NORMAL;
            LOGGER.warn("AsyncChat: main thread resumed, switching back to normal chat routing.");
        }
    }

    public ChatMode getMode() {
        return mode;
    }

    public boolean isNormal() {
        return mode == ChatMode.NORMAL;
    }

    public boolean isDegraded() {
        return mode == ChatMode.DEGRADED;
    }

    public void start() {
        if (running) return;
        running = true;
        lastTickNanos = System.nanoTime();
        mode = ChatMode.NORMAL;
        watchdogThread = new Thread(this::watchdogLoop, "AsyncChat-Watchdog");
        watchdogThread.setDaemon(true);
        watchdogThread.start();
        LOGGER.info("AsyncChat main-thread watchdog started.");
    }

    public void stop() {
        running = false;
        if (watchdogThread != null) {
            watchdogThread.interrupt();
            watchdogThread = null;
        }
        mode = ChatMode.NORMAL;
    }

    private void watchdogLoop() {
        long intervalMs = Math.max(50, config.watchdogIntervalMs);
        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                if (!playerRegistry.isEmpty()) {
                    long lastTick = lastTickNanos;
                    long idleMs = (System.nanoTime() - lastTick) / 1_000_000L;
                    if (idleMs > config.stuckThresholdMs && mode == ChatMode.NORMAL) {
                        mode = ChatMode.DEGRADED;
                        LOGGER.error("AsyncChat: main thread is not ticking ({} ms idle). Entering EMERGENCY chat mode; chat will be sent directly over Netty.", idleMs);
                    }
                }
                Thread.sleep(intervalMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Throwable t) {
                LOGGER.error("AsyncChat watchdog error", t);
                try {
                    Thread.sleep(intervalMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }
}