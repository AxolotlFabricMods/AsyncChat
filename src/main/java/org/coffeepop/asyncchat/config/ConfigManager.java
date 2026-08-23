package org.coffeepop.asyncchat.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("AsyncChat/Config");

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path path;
    private AsyncChatConfig config = new AsyncChatConfig();

    public ConfigManager() {
        this.path = FabricLoader.getInstance().getConfigDir().resolve("asyncchat.json");
    }

    public void load() {
        if (Files.exists(path)) {
            try {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                AsyncChatConfig loaded = GSON.fromJson(json, AsyncChatConfig.class);
                if (loaded == null) {
                    loaded = new AsyncChatConfig();
                }
                copyFields(config, loaded);
                normalize();
                LOGGER.info("Loaded AsyncChat config from {}", path);
            } catch (Exception e) {
                LOGGER.error("Failed to load AsyncChat config, using defaults", e);
                copyFields(config, new AsyncChatConfig());
                normalize();
            }
        } else {
            copyFields(config, new AsyncChatConfig());
            normalize();
            save();
            LOGGER.info("Created default AsyncChat config at {}", path);
        }
    }

    public void reload() {
        load();
    }

    public void save() {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(config), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.error("Failed to save AsyncChat config to {}", path, e);
        }
    }

    public AsyncChatConfig get() {
        return config;
    }

    private void normalize() {
        if (config.normalThreads < 1) config.normalThreads = 1;
        if (config.emergencyThreads < 1) config.emergencyThreads = 1;
        if (config.normalQueueSize < 1) config.normalQueueSize = 1;
        if (config.emergencyQueueSize < 1) config.emergencyQueueSize = 1;
        if (config.stuckThresholdMs < 100) config.stuckThresholdMs = 100;
        if (config.watchdogIntervalMs < 50) config.watchdogIntervalMs = 50;
        if (config.cooldownSeconds < 0) config.cooldownSeconds = 0;
        if (config.filters == null) config.filters = new java.util.ArrayList<>();
        if (config.format == null || config.format.isBlank()) config.format = "<%player%> %message%";
    }

    private static void copyFields(AsyncChatConfig target, AsyncChatConfig source) {
        target.enabled = source.enabled;
        target.normalThreads = source.normalThreads;
        target.normalQueueSize = source.normalQueueSize;
        target.emergencyThreads = source.emergencyThreads;
        target.emergencyQueueSize = source.emergencyQueueSize;
        target.stuckThresholdMs = source.stuckThresholdMs;
        target.watchdogIntervalMs = source.watchdogIntervalMs;
        target.format = source.format;
        target.filters = source.filters == null ? new java.util.ArrayList<>() : new java.util.ArrayList<>(source.filters);
        target.cooldownSeconds = source.cooldownSeconds;
        target.logChat = source.logChat;
    }
}