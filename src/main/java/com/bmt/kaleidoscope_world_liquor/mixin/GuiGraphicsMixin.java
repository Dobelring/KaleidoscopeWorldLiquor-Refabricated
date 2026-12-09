package com.bmt.kaleidoscope_world_liquor.mixin;

import com.bmt.kaleidoscope_world_liquor.event.MiscEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 附魔书的臻酿冷却尚未结束时显示该书的剩余进度，其余情况沿用原版冷却条。
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsMixin {

    @ModifyVariable(
        method = "itemCooldown",
        at = @At("STORE"),
        ordinal = 0
    )
    private float kwl$perBookCooldown(float cooldownPercent, ItemStack stack, int x, int y) {
        if (!stack.is(Items.ENCHANTED_BOOK)) {
            return cooldownPercent;
        }
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return cooldownPercent;
        }
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return cooldownPercent;
        }
        long cooldownUntil = customData.copyTag().getLong(MiscEvents.COOLDOWN_TAG).orElse(0L);
        long gameTime = level.getGameTime();
        return cooldownUntil <= gameTime
            ? cooldownPercent
            : Mth.clamp((float) (cooldownUntil - gameTime) / MiscEvents.COOLDOWN_TICKS, 0.0F, 1.0F);
    }
}
