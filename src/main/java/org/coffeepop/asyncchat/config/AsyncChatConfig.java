package org.coffeepop.asyncchat.config;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration for AsyncChat.
 *
 * <p>Fields are serialized by Gson. camelCase field names map to camelCase JSON keys.
 */
public class AsyncChatConfig {
    /** Master switch for the mod. When false, vanilla chat is left untouched. */
    public boolean enabled = true;

    /** Threads for the normal (non-stuck main thread) chat pipeline. */
    public int normalThreads = 2;

    /** Maximum queued messages for the normal pipeline. Extra messages are dropped. */
    public int normalQueueSize = 1024;

    /** Threads for the emergency pipeline used while the main thread is stuck. */
    public int emergencyThreads = 1;

    /** Maximum queued emergency messages. Extra messages are dropped. */
    public int emergencyQueueSize = 128;

    /** If the main thread has not ticked for this many milliseconds, switch to emergency mode. */
    public long stuckThresholdMs = 1000;

    /** How often the watchdog checks the main-thread heartbeat. */
    public long watchdogIntervalMs = 200;

    /** Chat display format. Use %player% and %message%. */
    public String format = "<%player%> %message%";

    /** Words that are blocked by the filter. */
    public List<String> filters = new ArrayList<>();

    /** Minimum seconds between messages from the same player. */
    public double cooldownSeconds = 1.0;

    /** Whether to log chat to the server console. */
    public boolean logChat = false;

    public AsyncChatConfig() {
        // Defaults are defined on the fields.
    }
}