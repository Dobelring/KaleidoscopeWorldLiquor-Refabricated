package com.bmt.kaleidoscope_world_liquor.event;

import com.bmt.kaleidoscope_world_liquor.init.ModSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;

public final class DrinkingSounds {
    private static final Identifier COOL_ICE_TEA_ITEM = Identifier.fromNamespaceAndPath("kaleidoscope_world_liquor", "cool_tea");
    private static final Identifier SOUR_PLUM_ITEM = Identifier.fromNamespaceAndPath("kaleidoscope_world_liquor", "sour_plum");

    private DrinkingSounds() {
    }

    private static boolean isSourPlum(ItemStack stack) {
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id != null && id.equals(SOUR_PLUM_ITEM);
    }

    /** 手持物品是否带本模组自定义喝声音效（酒柜客户端拦截判定用） */
    public static boolean hasCustomDrinkSound(ItemStack stack) {
        return isCoolIceTea(stack) || isSourPlum(stack) || isSmcIceTea(stack);
    }

    private static boolean isSmcIceTea(ItemStack stack) {
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id != null && id.getNamespace().equals("smc") && id.getPath().equals("ice_tea");
    }

    private static boolean isCoolIceTea(ItemStack stack) {
        // 1.20.1 语义：啜饮音只属于劲爽冰啤酒（cool_tea 精确匹配），
        // smc 冰红茶走自己的吞咽音，两者互不混音
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id != null && id.equals(COOL_ICE_TEA_ITEM);
    }

    public static void onTick(LivingEntity entity, ItemStack stack) {
        if (!(entity instanceof Player player) || !hasCustomDrinkSound(stack)) {
            return;
        }
        int ticks = stack.getUseDuration(player) - player.getUseItemRemainingTicks();
        if (player.level().isClientSide()) {
            if (ticks % 4 == 0 && stack.getUseAnimation() == ItemUseAnimation.DRINK && !isSmcIceTea(stack)) {
                playSoundNear(player, isSourPlum(stack) ? ModSounds.SOUR_PLUM_DRINK : ModSounds.COOL_ICE_TEA_DRINK);
            }
        } else if (ticks % 10 == 0 && !isCoolIceTea(stack)) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    isSourPlum(stack) ? ModSounds.SOUR_PLUM_DRINK : ModSounds.ICE_TEA_EAT,
                    SoundSource.PLAYERS, 0.5F, 1.0F);
        }
    }

    public static void onFinish(LivingEntity entity, ItemStack stack) {
        if (!(entity instanceof Player player) || player.level().isClientSide()
                || (!isSmcIceTea(stack) && !isSourPlum(stack))) {
            return;
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                isSourPlum(stack) ? ModSounds.SOUR_PLUM_DRINK : ModSounds.ICE_TEA_EAT,
                SoundSource.PLAYERS, 1.3F, 0.7F);
        // Only plain external SMC tea needs the fallback. Tavern handles all graded drinks.
        if (isSmcIceTea(stack) && net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("smc")
                && !stack.has(com.github.ysbbbbbb.kaleidoscopetavern.init.ModDataComponents.BREW_LEVEL)
                && stack.getComponentsPatch().isEmpty()) {
            BuiltInRegistries.MOB_EFFECT.get(Identifier.fromNamespaceAndPath("smc", "elbow_strike"))
                    .ifPresent(effect -> {
                        player.addEffect(new MobEffectInstance(effect, 1000, 2));
                        player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 1200, 1));
                        player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 2400));
                        player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 600));
                    });
        }
    }

    private static void playSoundNear(Player player, net.minecraft.sounds.SoundEvent sound) {
        player.level().playSound(player, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 0.5F, 1.0F);
    }
}
