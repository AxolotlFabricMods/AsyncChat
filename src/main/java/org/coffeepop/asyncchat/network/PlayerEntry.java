package org.coffeepop.asyncchat.network;

import net.minecraft.network.Connection;

import java.util.UUID;

/**
 * Thread-safe snapshot of a connected player plus the underlying Netty {@link Connection}.
 */
public record PlayerEntry(UUID playerId, String playerName, Connection connection) {
}