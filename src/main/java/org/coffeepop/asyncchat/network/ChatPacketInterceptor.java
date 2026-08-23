package org.coffeepop.asyncchat.network;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import org.coffeepop.asyncchat.Asyncchat;

/**
 * Netty pipeline handler that intercepts chat packets before they are queued for the Minecraft
 * main thread when AsyncChat is in emergency/degraded mode.
 */
public final class ChatPacketInterceptor extends ChannelInboundHandlerAdapter {
    private final Asyncchat mod;
    private final Connection connection;

    public ChatPacketInterceptor(Asyncchat mod, Connection connection) {
        this.mod = mod;
        this.connection = connection;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (mod != null && mod.getMonitor().isDegraded() && msg instanceof ServerboundChatPacket packet) {
            PlayerEntry entry = mod.getPlayerRegistry().get(connection);
            if (entry != null) {
                mod.getEmergencyChatExecutor().submit(entry, packet.message());
                // Consume the packet so the main thread does not try to process it later.
                return;
            }
        }

        ctx.fireChannelRead(msg);
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        if (mod != null) {
            mod.getPlayerRegistry().remove(connection);
        }
        super.channelInactive(ctx);
    }
}