package com.bmt.kaleidoscope_world_liquor;

import com.google.gson.JsonParser;
import java.io.IOException;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;

public final class LuckSettings {
    private static final float DEFAULT_CHANCE = 0.25F;
    private static volatile float chance = DEFAULT_CHANCE;

    private LuckSettings() {}

    static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(LuckSettings::reload);
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, manager, success) -> {
            if (success) {
                reload(server);
            }
        });
    }

    public static float chance() {
        return chance;
    }

    private static void reload(MinecraftServer server) {
        var id = KaleidoscopeWorldLiquor.id("loot_modifiers/luck.json");
        try (var reader = server.getResourceManager().openAsReader(id)) {
            var config = JsonParser.parseReader(reader).getAsJsonObject();
            float value = config.get("chance").getAsFloat();
            if (!Float.isFinite(value) || value < 0 || value > 1) {
                throw new IllegalArgumentException("chance must be between 0 and 1");
            }
            chance = value;
        } catch (IOException | RuntimeException ex) {
            chance = DEFAULT_CHANCE;
            KaleidoscopeWorldLiquor.LOGGER.warn("Cannot read {}, using default luck chance {}", id, DEFAULT_CHANCE, ex);
        }
    }
}
