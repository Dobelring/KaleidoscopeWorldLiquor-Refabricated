package com.bmt.kaleidoscope_world_liquor.init.smc;

import com.bmt.kaleidoscope_world_liquor.KaleidoscopeWorldLiquor;
import com.bmt.kaleidoscope_world_liquor.init.ModCompatItems;
import com.bmt.kaleidoscope_world_liquor.loot.RandomBrewLevelFunction;
import com.bmt.kaleidoscope_world_liquor.mixins.accessor.CompositeEntryBaseAccessor;
import com.bmt.kaleidoscope_world_liquor.mixins.accessor.LootItemAccessor;
import com.bmt.kaleidoscope_world_liquor.mixins.accessor.LootPoolSingletonContainerAccessor;
import com.bmt.kaleidoscope_world_liquor.mixins.accessor.LootTableAccessor;
import java.util.ArrayList;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.storage.loot.entries.CompositeEntryBase;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;

public final class SMCLootTableEvents {
    private SMCLootTableEvents() {
    }

    public static void register() {
        if (!FabricLoader.getInstance().isModLoaded("smc")) {
            return;
        }
        Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, KaleidoscopeWorldLiquor.id("random_brew_level"),
                RandomBrewLevelFunction.TYPE);
        LootTableEvents.ALL_LOADED.register((resources, tables) -> {
            for (var table : tables) {
                for (var pool : ((LootTableAccessor) table).kwl$getPools()) {
                    pool.entries.forEach(SMCLootTableEvents::applyToEntry);
                }
            }
        });
    }

    private static void applyToEntry(LootPoolEntryContainer entry) {
        if (entry instanceof CompositeEntryBase composite) {
            ((CompositeEntryBaseAccessor) composite).kwl$getChildren().forEach(SMCLootTableEvents::applyToEntry);
        } else if (entry instanceof LootItem lootItem) {
            var item = ((LootItemAccessor) lootItem).kwl$getItem().value();
            if (item == ModCompatItems.ICE_TEA || item == ModCompatItems.FRIENDS_DRINK) {
                var accessor = (LootPoolSingletonContainerAccessor) lootItem;
                var functions = new ArrayList<>(accessor.kwl$getFunctions());
                if (!functions.contains(RandomBrewLevelFunction.INSTANCE)) {
                    functions.add(RandomBrewLevelFunction.INSTANCE);
                    accessor.kwl$setFunctions(functions);
                    accessor.kwl$setCompositeFunction(LootItemFunctions.compose(functions));
                }
            }
        }
    }
}
