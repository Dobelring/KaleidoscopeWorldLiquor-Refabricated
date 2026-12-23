package com.bmt.kaleidoscope_world_liquor.event;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

// Only record stacks spawned by the dying entity inside its own loot call.
public final class DeathDrops {
    private static final ThreadLocal<DeathDrops> ACTIVE = new ThreadLocal<>();
    private final Entity owner;
    private final List<ItemEntity> drops = new ArrayList<>();

    private DeathDrops(Entity owner) {
        this.owner = owner;
    }

    public static void record(Entity owner, ItemEntity item) {
        DeathDrops active = ACTIVE.get();
        if (active != null && active.owner == owner && item != null) {
            active.drops.add(item);
        }
    }

    public static void collect(ServerLevel level, Entity owner, boolean duplicate, ItemStack head, Runnable original) {
        DeathDrops previous = ACTIVE.get();
        DeathDrops current = new DeathDrops(owner);
        ACTIVE.set(current);
        try {
            original.run();
        } finally {
            if (previous == null) {
                ACTIVE.remove();
            } else {
                ACTIVE.set(previous);
            }
        }
        for (ItemEntity item : current.drops) {
            if (!item.isAlive() || level.getEntity(item.getId()) != item) {
                continue;
            }
            if (ItemStack.isSameItemSameComponents(item.getItem(), head)) {
                head = ItemStack.EMPTY;
            }
            if (duplicate) {
                ItemEntity extra = new ItemEntity(level, item.getX(), item.getY(), item.getZ(), item.getItem().copy());
                extra.setDefaultPickUpDelay();
                level.addFreshEntity(extra);
            }
        }
        if (!head.isEmpty()) {
            owner.spawnAtLocation(level, head);
        }
    }
}
