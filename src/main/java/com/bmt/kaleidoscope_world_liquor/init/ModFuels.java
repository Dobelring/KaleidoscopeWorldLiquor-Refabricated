package com.bmt.kaleidoscope_world_liquor.init;

import com.bmt.kaleidoscope_world_liquor.block.BarCabinetBlock;
import com.bmt.kaleidoscope_world_liquor.block.BarCellarCabinetBlock;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

public final class ModFuels {
    private ModFuels() {
    }

    public static void register() {
        DefaultItemComponentEvents.MODIFY.register(context -> {
            CookingFuel cabinetFuel = cookingFuel(300);
            context.modify(item -> item instanceof BlockItem blockItem
                            && (blockItem.getBlock() instanceof BarCabinetBlock
                            || blockItem.getBlock() instanceof BarCellarCabinetBlock),
                    (components, item) -> components.set(DataComponents.COOKING_FUEL, cabinetFuel));

            var stepladder = BuiltInRegistries.ITEM.getValue(
                    Identifier.fromNamespaceAndPath("kaleidoscope_tavern", "stepladder"));
            if (stepladder != null && stepladder != Items.AIR) {
                context.modify(stepladder,
                        components -> components.set(DataComponents.COOKING_FUEL, cookingFuel(1800)));
            }
        });
    }

    private static CookingFuel cookingFuel(int ticks) {
        return new CookingFuel(new ResolvableInt.Constant(ticks), new ResolvableFloat.Constant(1.0F));
    }
}
