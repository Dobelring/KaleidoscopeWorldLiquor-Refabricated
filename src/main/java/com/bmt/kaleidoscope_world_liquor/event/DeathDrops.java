package com.bmt.kaleidoscope_world_liquor.event;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;

/** Collects item entities spawned during a single vanilla death drop. */
public final class DeathDrops {
    private static final ThreadLocal<List<ItemEntity>> CURRENT = new ThreadLocal<>();

    private DeathDrops() {
    }

    public static void collect(LivingEntity entity, DamageSource source, Runnable dropLoot) {
        List<ItemEntity> previous = CURRENT.get();
        List<ItemEntity> drops = new ArrayList<>();
        CURRENT.set(drops);
        try {
            dropLoot.run();
            EventHandlers.onLivingDrops(entity, source, List.copyOf(drops));
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }

    public static void add(ItemEntity drop) {
        List<ItemEntity> drops = CURRENT.get();
        if (drops != null) {
            drops.add(drop);
        }
    }
}
