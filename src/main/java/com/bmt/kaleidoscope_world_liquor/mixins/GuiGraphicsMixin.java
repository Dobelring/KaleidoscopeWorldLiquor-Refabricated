package com.bmt.kaleidoscope_world_liquor.mixins;

import com.bmt.kaleidoscope_world_liquor.event.BrewAcceleratorEventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 附魔书的臻酿冷却尚未结束时显示该书的剩余进度，其余情况沿用原版冷却条。
 */
@Mixin({GuiGraphics.class})
public abstract class GuiGraphicsMixin {
   @ModifyVariable(
      method = {"renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V"},
      at = {@At("STORE")},
      ordinal = 0
   )
   private float kaleidoscope_world_liquor$stackCooldown(float cooldownPercent, Font font, ItemStack stack, int x, int y, String text) {
      if (!(stack.getItem() instanceof EnchantedBookItem)) {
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
      long cooldownUntil = customData.copyTag().getLong("kaleidoscope_brew_cooldown_until");
      long gameTime = level.getGameTime();
      return cooldownUntil <= gameTime
         ? cooldownPercent
         : Mth.clamp((float) (cooldownUntil - gameTime) / BrewAcceleratorEventHandler.COOLDOWN_TICKS, 0.0F, 1.0F);
   }
}
