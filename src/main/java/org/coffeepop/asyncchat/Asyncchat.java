package org.coffeepop.asyncchat;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.coffeepop.asyncchat.chat.ChatPipeline;
import org.coffeepop.asyncchat.command.AsyncChatCommand;
import org.coffeepop.asyncchat.config.AsyncChatConfig;
import org.coffeepop.asyncchat.config.ConfigManager;
import org.coffeepop.asyncchat.core.ChatExecutor;
import org.coffeepop.asyncchat.core.EmergencyChatExecutor;
import org.coffeepop.asyncchat.core.MainThreadMonitor;
import org.coffeepop.asyncchat.dispatcher.ChatBroadcastGuard;
import org.coffeepop.asyncchat.dispatcher.EmergencyBroadcaster;
import org.coffeepop.asyncchat.dispatcher.ServerBroadcaster;
import org.coffeepop.asyncchat.event.ChatEventListener;
import org.coffeepop.asyncchat.network.PlayerRegistry;
import org.coffeepop.asyncchat.processor.CooldownProcessor;
import org.coffeepop.asyncchat.processor.FilterProcessor;
import org.coffeepop.asyncchat.processor.FormatProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class Asyncchat implements ModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("AsyncChat");

    private static Asyncchat INSTANCE;

    private ConfigManager configManager;
    private PlayerRegistry playerRegistry;
    private MainThreadMonitor monitor;
    private ChatExecutor chatExecutor;
    private EmergencyChatExecutor emergencyChatExecutor;
    private ChatBroadcastGuard broadcastGuard;

    @Override
    public void onInitialize() {
        INSTANCE = this;

        this.configManager = new ConfigManager();
        this.configManager.load();

        AsyncChatConfig config = configManager.get();
        this.playerRegistry = new PlayerRegistry();
        this.monitor = new MainThreadMonitor(config, playerRegistry);
        this.broadcastGuard = new ChatBroadcastGuard();

        ChatPipeline normalPipeline = new ChatPipeline(List.of(
                new CooldownProcessor(config),
                new FilterProcessor(config),
                new FormatProcessor(config)
        ));
        ChatPipeline emergencyPipeline = new ChatPipeline(List.of(
                new CooldownProcessor(config),
                new FilterProcessor(config),
                new FormatProcessor(config)
        ));

        ServerBroadcaster serverBroadcaster = new ServerBroadcaster(broadcastGuard);
        EmergencyBroadcaster emergencyBroadcaster = new EmergencyBroadcaster(playerRegistry, config);

        this.chatExecutor = new ChatExecutor(config, normalPipeline, serverBroadcaster);
        this.emergencyChatExecutor = new EmergencyChatExecutor(config, emergencyPipeline, emergencyBroadcaster);

        new ChatEventListener(this).register();
        AsyncChatCommand.register(this);

        ServerLifecycleEvents.SERVER_STARTED.register(server -> monitor.start());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> shutdown());

        LOGGER.info("AsyncChat initialized. Normal threads: {}, emergency threads: {}, stuck threshold: {} ms",
                config.normalThreads, config.emergencyThreads, config.stuckThresholdMs);
    }

    public static Asyncchat get() {
        return INSTANCE;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public PlayerRegistry getPlayerRegistry() {
        return playerRegistry;
    }

    public MainThreadMonitor getMonitor() {
        return monitor;
    }

    public ChatExecutor getChatExecutor() {
        return chatExecutor;
    }

    public ChatBroadcastGuard getBroadcastGuard() {
        return broadcastGuard;
    }

    public EmergencyChatExecutor getEmergencyChatExecutor() {
        return emergencyChatExecutor;
    }

    public void shutdown() {
        if (monitor != null) {
            monitor.stop();
        }
        if (chatExecutor != null) {
            chatExecutor.shutdown();
        }
        if (emergencyChatExecutor != null) {
            emergencyChatExecutor.shutdown();
        }
    }
}