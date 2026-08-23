package org.coffeepop.asyncchat.core;

public enum ChatMode {
    /** Normal operation: messages are processed asynchronously and broadcast on the main thread. */
    NORMAL,

    /**
     * Emergency operation: the main thread appears stuck/not ticking. Chat is handled through the
     * Netty pipeline and sent directly without waiting for the main thread.
     */
    DEGRADED
}