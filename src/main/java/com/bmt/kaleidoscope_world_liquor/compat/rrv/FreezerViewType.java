package com.bmt.kaleidoscope_world_liquor.compat.rrv;

import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
import cc.cassian.rrv.common.recipe.inventory.RecipeViewMenu;
import com.bmt.kaleidoscope_world_liquor.init.ModBlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public class FreezerViewType implements ReliableClientRecipeType {
    public static final FreezerViewType INSTANCE = new FreezerViewType();

    private FreezerViewType() {
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.kaleidoscope_world_liquor.freezer");
    }

    @Override
    public int getDisplayWidth() {
        return 175;
    }

    @Override
    public int getDisplayHeight() {
        return 145;
    }

    @Override
    public @Nullable Identifier getGuiTexture() {
        return Identifier.fromNamespaceAndPath("kaleidoscope_world_liquor", "textures/gui/jei/freezer.png");
    }

    @Override
    public int getSlotCount() {
        return 7;
    }

    @Override
    public void placeSlots(RecipeViewMenu.SlotDefinition slotDefinition) {
        slotDefinition.addItemSlot(0, 10, 9);
        for (int i = 0; i < 4; i++) {
            slotDefinition.addItemSlot(i + 1, 30 + i * 18, 9);
        }
        slotDefinition.addItemSlot(5, 115, 100);
        slotDefinition.addItemSlot(6, 152, 86);
    }

    @Override
    public Identifier getId() {
        return Identifier.fromNamespaceAndPath("kaleidoscope_world_liquor", "freezer");
    }

    @Override
    public ItemStack getIcon() {
        return ModBlocks.FREEZER.asItem().getDefaultInstance();
    }
}
