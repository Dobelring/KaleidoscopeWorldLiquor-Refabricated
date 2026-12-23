package com.bmt.kaleidoscope_world_liquor.client.event;

import com.bmt.kaleidoscope_world_liquor.api.IGlowingEntity;
import com.bmt.kaleidoscope_world_liquor.init.ModEffects;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;

import java.util.HashSet;
import java.util.Set;

@Environment(EnvType.CLIENT)
public final class HostileDetectionHandler {
    private static final Set<Entity> highlighted = new HashSet<>();

    private HostileDetectionHandler() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(HostileDetectionHandler::tick);
    }

    private static void tick(Minecraft client) {
        var player = client.player;
        boolean hostile = player != null && player.hasEffect(ModEffects.HOSTILE_DETECTION);
        boolean treasure = player != null && player.hasEffect(ModEffects.TREASURE_SENSE);
        highlighted.removeIf(entity -> {
            if (entity.level() == client.level && entity.isAlive()
                    && (entity instanceof MinecartChest ? treasure : hostile)
                    && player.distanceToSqr(entity) <= (entity instanceof MinecartChest ? 576 : 1024)) {
                return false;
            }
            ((IGlowingEntity) entity).setModGlowing(false);
            return true;
        });
        if (client.level == null || (!hostile && !treasure) || client.isPaused()) {
            return;
        }
        if (hostile) {
            for (Mob mob : client.level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32),
                    mob -> mob instanceof Enemy && mob.isAlive() && player.distanceToSqr(mob) <= 1024)) {
                highlight(mob);
            }
        }
        if (treasure) {
            for (MinecartChest cart : client.level.getEntitiesOfClass(MinecartChest.class, player.getBoundingBox().inflate(24),
                    cart -> cart.isAlive() && player.distanceToSqr(cart) <= 576)) {
                highlight(cart);
            }
        }
    }

    private static void highlight(Entity entity) {
        if (highlighted.add(entity)) {
            ((IGlowingEntity) entity).setModGlowing(true);
        }
    }
}
