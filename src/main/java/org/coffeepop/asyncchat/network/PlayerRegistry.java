package org.coffeepop.asyncchat.network;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.coffeepop.asyncchat.mixin.ServerCommonPacketListenerAccessor;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Stores connected players with their Netty connections.
 *
 * <p>Updated from server play join/disconnect events during normal operation, and also cleaned up
 * from the Netty pipeline when a channel closes (so emergency mode does not broadcast to stale
 * connections).
 */
public final class PlayerRegistry {
    private final ConcurrentMap<net.minecraft.network.Connection, PlayerEntry> byConnection = new ConcurrentHashMap<>();

    public void register(ServerGamePacketListenerImpl handler) {
        net.minecraft.network.Connection connection = ((ServerCommonPacketListenerAccessor) handler).asyncchat$getConnection();
        PlayerEntry entry = new PlayerEntry(
                handler.player.getUUID(),
                handler.player.getGameProfile().name(),
                connection
        );
        byConnection.put(connection, entry);
    }

    public void unregister(ServerGamePacketListenerImpl handler) {
        net.minecraft.network.Connection connection = ((ServerCommonPacketListenerAccessor) handler).asyncchat$getConnection();
        byConnection.remove(connection);
    }

    public void remove(net.minecraft.network.Connection connection) {
        byConnection.remove(connection);
    }

    public PlayerEntry get(net.minecraft.network.Connection connection) {
        return byConnection.get(connection);
    }

    public List<PlayerEntry> snapshot() {
        return new ArrayList<>(byConnection.values());
    }

    public boolean isEmpty() {
        return byConnection.isEmpty();
    }
}