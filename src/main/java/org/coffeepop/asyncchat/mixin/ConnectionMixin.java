package org.coffeepop.asyncchat.mixin;

import io.netty.channel.ChannelPipeline;
import net.minecraft.network.Connection;
import org.coffeepop.asyncchat.Asyncchat;
import org.coffeepop.asyncchat.network.ChatPacketInterceptor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public class ConnectionMixin {
    @Inject(method = "configurePacketHandler", at = @At("TAIL"))
    private void asyncchat$addChatInterceptor(ChannelPipeline pipeline, CallbackInfo ci) {
        if (pipeline.get("asyncchat_chat_interceptor") == null) {
            pipeline.addBefore("packet_handler", "asyncchat_chat_interceptor",
                    new ChatPacketInterceptor(Asyncchat.get(), (Connection) (Object) this));
        }
    }
}