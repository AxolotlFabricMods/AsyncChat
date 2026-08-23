package org.coffeepop.asyncchat.dispatcher;

/**
 * Guards against AsyncChat re-triggering its own {@code ALLOW_CHAT_MESSAGE} handler while it is
 * broadcasting a message that was already processed off the main thread.
 *
 * <p>The flag is thread-local because the normal broadcast is scheduled back onto the Minecraft
 * server thread, and that same thread runs the Fabric message event callbacks.
 */
public final class ChatBroadcastGuard {
    private final ThreadLocal<Boolean> broadcasting = ThreadLocal.withInitial(() -> Boolean.FALSE);

    public boolean isBroadcasting() {
        return Boolean.TRUE.equals(broadcasting.get());
    }

    public void runWithGuard(Runnable action) {
        boolean previous = isBroadcasting();
        broadcasting.set(Boolean.TRUE);
        try {
            action.run();
        } finally {
            broadcasting.set(previous);
        }
    }
}