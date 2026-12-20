package org.coffeepop.asyncchat.command;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.Permissions;
import org.coffeepop.asyncchat.Asyncchat;
import org.coffeepop.asyncchat.core.ChatMode;

import java.util.List;

public final class AsyncChatCommand {
    private AsyncChatCommand() {
    }

    public static void register(Asyncchat mod) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                register(dispatcher, mod)
        );
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher, Asyncchat mod) {
        dispatcher.register(Commands.literal("asyncchat")
                .then(Commands.literal("status")
                        .executes(ctx -> {
                            ChatMode mode = mod.getMonitor().getMode();
                            int players = mod.getPlayerRegistry().snapshot().size();
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "AsyncChat status: mode=" + mode
                                            + ", onlineConnections=" + players
                                            + ", configEnabled=" + mod.getConfigManager().get().enabled
                            ), false);
                            return 1;
                        }))
                .then(Commands.literal("reload")
                        .requires(new PermissionProviderCheck<>(new PermissionCheck.Require(Permissions.COMMANDS_ADMIN)))
                        .executes(ctx -> {
                            mod.getConfigManager().reload();
                            ctx.getSource().sendSuccess(() -> Component.literal("AsyncChat config reloaded."), true);
                            return 1;
                        }))
        );
    }
}
