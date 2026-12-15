package com.bmt.kaleidoscope_world_liquor.compat.rrv;

import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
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
    public Identifier getId() {
        return Identifier.fromNamespaceAndPath("kaleidoscope_world_liquor", "freezer");
    }

    @Override
    public ItemStack getIcon() {
        return ModBlocks.FREEZER.asItem().getDefaultInstance();
    }
}
