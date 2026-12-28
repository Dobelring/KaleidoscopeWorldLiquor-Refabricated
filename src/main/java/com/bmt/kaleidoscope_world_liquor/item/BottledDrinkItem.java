package com.bmt.kaleidoscope_world_liquor.item;

import com.bmt.kaleidoscope_world_liquor.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopetavern.item.IHasContainer;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BottledDrinkItem extends Item implements IHasContainer {
    public BottledDrinkItem(@NotNull Properties properties) {
        super(properties);
    }

    public Item getContainerItem() {
        return Items.GLASS_BOTTLE;
    }

    public UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.DRINK;
    }

    public int getUseDuration(@NotNull ItemStack stack) {
        return 32;
    }

    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        if (this == ModItems.COLA) {
            tooltip.add(
                Component.empty()
                    .append(Component.translatable("item.kaleidoscope_world_liquor.cola.tooltip.front").withStyle(ChatFormatting.GRAY))
                    .append(Component.translatable("item.kaleidoscope_world_liquor.cola.tooltip.back").withStyle(style -> style.withColor(8606770)))
            );
        }

        if (this == ModItems.TONIC_WATER) {
            tooltip.add(
                Component.empty()
                    .append(Component.translatable("item.kaleidoscope_world_liquor.tonic_water.tooltip.front").withStyle(ChatFormatting.GRAY))
                    .append(Component.translatable("item.kaleidoscope_world_liquor.tonic_water.tooltip.back").withStyle(ChatFormatting.WHITE))
            );
        }
    }

    @Override
    @NotNull
    public ItemStack finishUsingItem(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity) {
        FoodProperties food = getFoodProperties();
        if (!level.isClientSide && food != null) {
            for (var effect : food.getEffects()) {
                if (effect.getFirst() != null && level.random.nextFloat() < effect.getSecond()) {
                    entity.addEffect(new MobEffectInstance(effect.getFirst()));
                }
            }
        }
        if (entity instanceof ServerPlayer serverPlayer) {
            CriteriaTriggers.CONSUME_ITEM.trigger(serverPlayer, stack);
            serverPlayer.awardStat(Stats.ITEM_USED.get(this));
        }
        if (!(entity instanceof Player player && player.getAbilities().instabuild)) {
            stack.shrink(1);
            if (entity instanceof Player drinker) {
                ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                if (!drinker.getInventory().add(bottle)) drinker.drop(bottle, false);
            }
        }
        return stack;
    }
}
