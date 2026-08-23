package org.coffeepop.asyncchat.event;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;
import org.coffeepop.asyncchat.Asyncchat;
import org.coffeepop.asyncchat.chat.ChatContext;

public final class ChatEventListener {
    private final Asyncchat mod;

    public ChatEventListener(Asyncchat mod) {
        this.mod = mod;
    }

    public void register() {
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register(this::onAllowChat);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> mod.getPlayerRegistry().register(handler));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> mod.getPlayerRegistry().unregister(handler));
        ServerTickEvents.END_SERVER_TICK.register(server -> mod.getMonitor().onServerTick());
    }

    private boolean onAllowChat(PlayerChatMessage message, ServerPlayer sender, ChatType.Bound boundChatType) {
        if (!mod.getConfigManager().get().enabled) {
            return true;
        }

        // This is AsyncChat's own broadcast after the async pipeline. Let it through.
        if (mod.getBroadcastGuard().isBroadcasting()) {
            return true;
        }

        String raw = message.signedContent();
        ChatContext context = ChatContext.normal(
                sender.getUUID(),
                sender.getGameProfile().name(),
                raw,
                message,
                boundChatType
        );
        mod.getChatExecutor().submit(context, sender.level().getServer());

        // AsyncChat re-broadcasts the message itself after the async pipeline finishes.
        return false;
    }
}