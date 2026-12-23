package com.bmt.kaleidoscope_world_liquor.event;

import com.bmt.kaleidoscope_world_liquor.init.ModEffects;
import com.bmt.kaleidoscope_world_liquor.init.ModTags;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;


/**
 * 淘金热（treasure_guide）/ 斩首（beheading）/ 春野之息（bonemeal_spreader）/
 * 冰霜行者（frost_walker）/ 多段跳摔落豁免（multi_jump，mixin 部分）的服务端逻辑。
 */
public final class EventHandlers {
    private static final RandomSource RANDOM = RandomSource.create();

    private EventHandlers() {
    }

    public static void register() {
        // ===== 淘金热：挖方块双倍掉落 =====
        PlayerBlockBreakEvents.AFTER.register(EventHandlers::onBlockBreak);
        // ===== 骨粉扩散（春野之息）与冰霜行者：玩家 tick =====
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            // 每个玩家在 PlayerTick 的等效：在服务端 tick 末尾遍历在线玩家
            for (Player player : server.getPlayerList().getPlayers()) {
                if (player.isSpectator()) {
                    continue;
                }
                var frost = player.getEffect(ModEffects.FROST_WALKER);
                if (frost != null) {
                    applyFrostWalker(player, frost.getAmplifier());
                }
                var bonemeal = player.getEffect(ModEffects.BONEMEAL_SPREADER);
                if (bonemeal != null && bonemeal.getDuration() % 20 == 0) {
                    int amplifier = bonemeal.getAmplifier();
                    spreadBonemealOnGround(player, amplifier);
                    if (bonemeal.getDuration() % 40 == 0) {
                        spreadBonemealOnPlants(player, amplifier);
                    }
                }
            }
        });
    }

    public static boolean rollBeheading(LivingEntity target, DamageSource source) {
        if (!(source.getDirectEntity() instanceof LivingEntity attacker) || !target.isAlive()) {
            return false;
        }
        if (ModEffects.ELBOW_STRIKE != null && attacker.hasEffect(ModEffects.ELBOW_STRIKE)) {
            attacker.playSound(com.bmt.kaleidoscope_world_liquor.init.ModSounds.ICE_TEA_EAT, 0.6F, 1.0F);
        }
        var effect = attacker.getEffect(ModEffects.BEHEADING);
        return effect != null && !target.getType().is(ModTags.BOSSES)
                && RANDOM.nextDouble() < 0.04 + effect.getAmplifier() * 0.03;
    }

    public static float adjustDamage(LivingEntity target, DamageSource source, float amount) {
        if (source.getDirectEntity() instanceof Player player && isMeleeAttack(source)) {
            var crit = player.getEffect(ModEffects.GROUND_CRIT);
            if (crit != null && !isVanillaCrit(player) && RANDOM.nextDouble() < 0.2 + crit.getAmplifier() * 0.1) {
                amount *= 1.5F;
                player.crit(target);
            }
        }
        var tequila = target.getEffect(ModEffects.TEQUILA);
        if (tequila == null) {
            return amount;
        }
        float cap = Math.max(0.05F, 0.4F - tequila.getAmplifier() * 0.05F);
        return Math.min(amount, target.getMaxHealth() * cap);
    }

    public static boolean rollTreasure(DamageSource source) {
        if (!(source.getEntity() instanceof LivingEntity attacker)) {
            return false;
        }
        var effect = attacker.getEffect(ModEffects.TREASURE_GUIDE);
        return effect != null && RANDOM.nextDouble() < 0.15 + effect.getAmplifier() * 0.05;
    }

    private static boolean isMeleeAttack(DamageSource source) {
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE) || source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) {
            return false;
        }
        return source.getDirectEntity() != null && source.getDirectEntity() == source.getEntity();
    }

    private static boolean isVanillaCrit(Player player) {
        return !player.onGround()
                && !player.onClimbable()
                && !player.isInWater()
                && !player.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS)
                && !player.isPassenger()
                && player.getDeltaMovement().y < 0.0;
    }

    public static ItemStack getEntityHead(LivingEntity entity) {
        if (entity.getClass() == Zombie.class) {
            return new ItemStack(Items.ZOMBIE_HEAD);
        } else if (entity.getClass() == Skeleton.class) {
            return new ItemStack(Items.SKELETON_SKULL);
        } else if (entity instanceof Creeper) {
            return new ItemStack(Items.CREEPER_HEAD);
        } else if (entity instanceof WitherSkeleton) {
            return new ItemStack(Items.WITHER_SKELETON_SKULL);
        } else if (entity instanceof Player player) {
            ItemStack playerHead = new ItemStack(Items.PLAYER_HEAD);
            // 1.21.11 玩家头用 profile 组件
            playerHead.set(DataComponents.PROFILE, net.minecraft.world.item.component.ResolvableProfile.createResolved(player.getGameProfile()));
            return playerHead;
        }
        return ItemStack.EMPTY;
    }

    /** 淘金热：挖掘作物 15%/矿石 20% 概率补一份掉落 */
    private static void onBlockBreak(net.minecraft.world.level.Level world, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity) {
        if (world.isClientSide() || player == null || player.isCreative() || !player.hasCorrectToolForDrops(state)) {
            return;
        }
        var effect = player.getEffect(ModEffects.TREASURE_GUIDE);
        if (effect == null) {
            return;
        }
        int amplifier = effect.getAmplifier();
        double baseChance = 0.0;
        if (state.is(BlockTags.CROPS) || state.getBlock() instanceof CropBlock) {
            baseChance = 0.15;
        } else if (state.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, net.minecraft.resources.Identifier.fromNamespaceAndPath("c", "ores")))) {
            baseChance = 0.2;
        }
        if (baseChance <= 0.0) {
            return;
        }
        double totalChance = baseChance + amplifier * 0.05;
        if (RANDOM.nextDouble() < totalChance && world instanceof ServerLevel serverLevel) {
            LootParams.Builder params = new LootParams.Builder(serverLevel)
                    .withParameter(LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(pos))
                    .withParameter(LootContextParams.TOOL, player.getMainHandItem())
                    .withOptionalParameter(LootContextParams.THIS_ENTITY, player)
                    .withOptionalParameter(LootContextParams.BLOCK_ENTITY, blockEntity);
            for (ItemStack drop : state.getDrops(params)) {
                if (!drop.isEmpty()) {
                    ItemEntity itemEntity = new ItemEntity(serverLevel,
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop.copy());
                    itemEntity.setDefaultPickUpDelay();
                    serverLevel.addFreshEntity(itemEntity);
                }
            }
        }
    }

    private static void applyFrostWalker(Player player, int amplifier) {
        if (!(player.level() instanceof ServerLevel level) || !player.onGround()) {
            return;
        }
        BlockPos center = player.blockPosition();
        int radius = Math.min(16, amplifier + 3);
        BlockState ice = net.minecraft.world.level.block.Blocks.FROSTED_ICE.defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -1, -radius), center.offset(radius, -1, radius))) {
            if (pos.closerToCenterThan(player.position(), radius) && level.isEmptyBlock(pos.above())
                    && level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.WATER)
                    && level.getFluidState(pos).isSource() && ice.canSurvive(level, pos)
                    && level.isUnobstructed(ice, pos, net.minecraft.world.phys.shapes.CollisionContext.empty())
                    && level.setBlockAndUpdate(pos, ice)) {
                level.scheduleTick(pos.immutable(), ice.getBlock(), 60 + RANDOM.nextInt(61));
            }
        }
    }

    /** 春野之息：地面骨粉 */
    private static void spreadBonemealOnGround(Player player, int amplifier) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos playerPos = player.blockPosition();
        int range = 1 + amplifier;
        BlockPos targetPos = playerPos.offset(RANDOM.nextInt(range * 2 + 1) - range, 0, RANDOM.nextInt(range * 2 + 1) - range);
        applyBonemealIfGround(level, targetPos, player);
        applyBonemealIfGround(level, targetPos.below(), player);
    }

    /** 春野之息：植物骨粉 */
    private static void spreadBonemealOnPlants(Player player, int amplifier) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos playerPos = player.blockPosition();
        int range = 1 + amplifier;
        BlockPos targetPos = playerPos.offset(RANDOM.nextInt(range * 2 + 1) - range, 0, RANDOM.nextInt(range * 2 + 1) - range);
        applyBonemealIfPlant(level, targetPos, player);
        applyBonemealIfPlant(level, targetPos.below(), player);
    }

    private static void applyBonemealIfGround(ServerLevel level, BlockPos pos, Player player) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock && !isPlantBlock(state)) {
            net.minecraft.world.item.BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, pos);
        }
    }

    private static void applyBonemealIfPlant(ServerLevel level, BlockPos pos, Player player) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock && isPlantBlock(state)) {
            net.minecraft.world.item.BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, pos);
        }
    }

    private static boolean isPlantBlock(BlockState state) {
        if (!state.is(BlockTags.CROPS) && !state.is(BlockTags.SAPLINGS) && !state.is(BlockTags.FLOWERS)) {
            Block block = state.getBlock();
            return block instanceof CropBlock || block instanceof VineBlock || block instanceof CaveVines
                    || block instanceof BambooStalkBlock || block instanceof SugarCaneBlock
                    || block instanceof CactusBlock || block instanceof NetherWartBlock
                    || block instanceof CocoaBlock || block instanceof SweetBerryBushBlock;
        }
        return true;
    }
}
