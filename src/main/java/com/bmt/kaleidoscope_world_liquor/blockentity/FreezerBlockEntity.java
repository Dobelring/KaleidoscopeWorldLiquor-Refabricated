package com.bmt.kaleidoscope_world_liquor.blockentity;

import com.bmt.kaleidoscope_world_liquor.block.FreezerBlock;
import com.bmt.kaleidoscope_world_liquor.crafting.FreezerInput;
import com.bmt.kaleidoscope_world_liquor.util.ItemUtils;
import com.bmt.kaleidoscope_world_liquor.crafting.FreezerRecipeSerializer;
import com.bmt.kaleidoscope_world_liquor.crafting.FreezerRecipe;
import com.bmt.kaleidoscope_world_liquor.init.ModBlockEntities;
import com.bmt.kaleidoscope_world_liquor.init.ModRecipes;
import com.github.ysbbbbbb.kaleidoscopetavern.util.fluids.CustomFluidTank;
import com.github.ysbbbbbb.kaleidoscopetavern.util.neo.ItemStackHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * 冰柜 BE：CustomFluidTank(1000mB=FluidConstants.BUCKET) + 输入 4 槽；
 * 输出为虚槽（outputCount/输出贴图）。逻辑与 1.20.1 一致；
 * 配方 id 由 RecipeHolder 携带，BE 另存 holder id 用于跨存档恢复。
 * <p>
 * 漏斗与管道经 Fabric Transfer API 投入材料和取出成品。需要容器的成品只能手取。
 */
public class FreezerBlockEntity extends BaseBlockEntity {
    private static final String TANK = "Tank";
    private static final String INVENTORY = "Inventory";
    private static final String PROGRESS = "Progress";
    private static final String MAX_PROGRESS = "MaxProgress";
    private static final String OUTPUT_COUNT = "OutputCount";
    private static final String MAX_OUTPUT_COUNT = "MaxOutputCount";
    private static final String REDSTONE_POWERED = "RedstonePowered";
    private static final String OUTPUT_TEXTURE = "OutputTexture";
    private static final String RECIPE_ID = "RecipeId";

    /** 官方 1.2.0：禁止塞入冰箱的物品黑名单（工具/盔甲/桶/潜影盒/碗/花盆/玻璃瓶等） */
    public static final TagKey<net.minecraft.world.item.Item> FREEZER_BLACKLIST = TagKey.create(
            net.minecraft.core.registries.Registries.ITEM, Identifier.fromNamespaceAndPath("kaleidoscope_world_liquor", "freezer_blacklist"));

    public final CustomFluidTank tank;
    public final ItemStackHandler inputInventory;

    private int progress = 0;
    private int maxProgress = 0;
    private int outputCount = 0;
    // 旧存档缺少快照时暂存剩余份数，配方恢复后可在下一次读档取回，开新批次时失效。
    private int unresolvedOutputCount;
    /** 官方 1.1.11：配方完成时的满额产量，渲染器据 {@code min(1, count/maxOutputCount)} 把成品贴图从底部升到顶部 */
    private int maxOutputCount = 0;
    @Nullable
    private Identifier outputTexture = null;
    private boolean redstonePowered = false;
    @Nullable
    private Identifier pendingRecipeId = null;
    /**
     * loadAdditional（区块加载/数据同步路径）禁止触碰世界（setBlockAndUpdate 会经
     * getChunk 阻塞等待未加载完的邻块 → 服务器 watchdog 死锁），配方重查延迟到 tick。
     */
    private boolean needsRecipeRestore = false;
    @Nullable
    private RecipeHolder<FreezerRecipe> cachedRecipe = null;
    @Nullable
    private RecipeHolder<FreezerRecipe> recipe = null;

    private final Storage<ItemVariant> inputStorage = new CombinedStorage<>(List.of(
            new InputSlot(0), new InputSlot(1), new InputSlot(2), new InputSlot(3)));
    private final Storage<ItemVariant> outputStorage = new OutputSlot();

    private final class InputSlot extends SingleStackStorage {
        private final int slot;

        private InputSlot(int slot) {
            this.slot = slot;
        }

        @Override
        protected ItemStack getStack() {
            return inputInventory.getStackInSlot(this.slot);
        }

        @Override
        protected void setStack(ItemStack stack) {
            // Snapshot writes and rollbacks must not start a recipe.
            inputInventory.getStacks().set(this.slot, stack);
        }

        @Override
        public boolean supportsInsertion() {
            return !isWorking() && !hasOutput();
        }

        @Override
        protected boolean canInsert(ItemVariant resource) {
            return inputInventory.isItemValid(this.slot, resource.toStack());
        }

        @Override
        public boolean supportsExtraction() {
            return false;
        }

        @Override
        protected boolean canExtract(ItemVariant resource) {
            return false;
        }

        @Override
        protected int getCapacity(ItemVariant resource) {
            return Math.min(super.getCapacity(resource), inputInventory.getSlotLimit(this.slot));
        }

        @Override
        protected void onFinalCommit() {
            onContentsChanged();
        }
    }

    private final class OutputSlot extends SingleStackStorage {
        @Override
        protected ItemStack getStack() {
            FreezerRecipe outputRecipe = recipe == null ? null : recipe.value();
            return outputCount > 0 && outputRecipe != null && outputRecipe.carrier().isEmpty()
                    ? outputRecipe.result().create().copyWithCount(outputCount) : ItemStack.EMPTY;
        }

        @Override
        protected void setStack(ItemStack stack) {
            outputCount = stack.getCount();
        }

        @Override
        public boolean supportsInsertion() {
            return false;
        }

        @Override
        protected boolean canInsert(ItemVariant resource) {
            return false;
        }

        @Override
        protected void onFinalCommit() {
            onOutputChanged();
        }
    }

    public FreezerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FREEZER_BE, pos, state);
        this.tank = new CustomFluidTank(FluidConstants.BUCKET, this::onTankChanged) {
            @Override
            public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
                // 有产出或工作中不接受注入（1.20.1 tank.fill 守卫同款）
                if (FreezerBlockEntity.this.hasOutput() || FreezerBlockEntity.this.isWorking()) {
                    return 0L;
                }
                return super.insert(resource, maxAmount, transaction);
            }
        };
        this.inputInventory = new ItemStackHandler(4) {
            @Override
            protected void onContentsChanged(int slot) {
                FreezerBlockEntity.this.onContentsChanged();
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                // 官方 1.2.0：黑名单拦截 + 带容器物的物品（桶等）禁入
                return !FreezerBlockEntity.this.hasOutput() && !FreezerBlockEntity.this.isWorking()
                        && !stack.is(FREEZER_BLACKLIST) && ItemUtils.getContainerItem(stack) == net.minecraft.world.item.Items.AIR
                        && super.isItemValid(slot, stack);
            }

            @Override
            public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                return !FreezerBlockEntity.this.hasOutput() && !FreezerBlockEntity.this.isWorking()
                        && !stack.isEmpty() && !stack.is(FREEZER_BLACKLIST)
                        && ItemUtils.getContainerItem(stack) == net.minecraft.world.item.Items.AIR
                        ? super.insertItem(slot, stack, simulate)
                        : stack;
            }

            // 官方 1.2.0：自动化只能取出不带容器物的输入
            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (!FreezerBlockEntity.this.isWorking() && amount > 0) {
                    ItemStack stack = this.getStackInSlot(slot);
                    if (!stack.isEmpty() && ItemUtils.getContainerItem(stack) == net.minecraft.world.item.Items.AIR) {
                        int extractCount = Math.min(amount, stack.getCount());
                        if (extractCount <= 0) {
                            return ItemStack.EMPTY;
                        }
                        ItemStack extracted = stack.copyWithCount(extractCount);
                        if (!simulate) {
                            ItemStack remaining = stack.copy();
                            remaining.shrink(extractCount);
                            this.setStackInSlot(slot, remaining.isEmpty() ? ItemStack.EMPTY : remaining);
                        }
                        return extracted;
                    }
                    return ItemStack.EMPTY;
                }
                return ItemStack.EMPTY;
            }
        };
    }

    private void onTankChanged() {
        this.refresh();
        if (level != null && !level.isClientSide()) {
            this.checkForMatchingRecipe();
        }
    }

    private boolean suppressInputUpdates = false;

    private void onContentsChanged() {
        if (this.suppressInputUpdates) {
            return;
        }
        this.refresh();
        if (level != null && !level.isClientSide()) {
            this.checkForMatchingRecipe();
        }
    }

    /** 官方 1.2.0：配方匹配启动期间的静默清槽（避免触发重复配方检查） */
    private void clearInputsSilently() {
        this.suppressInputUpdates = true;
        try {
            for (int i = 0; i < 4; i++) {
                this.inputInventory.setStackInSlot(i, ItemStack.EMPTY);
            }
        } finally {
            this.suppressInputUpdates = false;
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, FreezerBlockEntity be) {
        if (!level.isClientSide()) {
            if (be.needsRecipeRestore) {
                be.needsRecipeRestore = false;
                be.restoreRecipe();
                return;
            }
            if (state.getValue(FreezerBlock.WORKING)) {
                be.progress++;
                if (be.progress >= be.maxProgress) {
                    be.finishCrafting(state, level, pos);
                }
                if (be.progress % 20 == 0) {
                    be.refresh();
                    level.sendBlockUpdated(pos, state, state, 3);
                }
            }
        }
    }

    private List<RecipeHolder<FreezerRecipe>> freezerRecipes() {
        return List.copyOf(level.recipeAccess().getSynchronizedRecipes().getAllOfType(ModRecipes.FREEZER_RECIPE_TYPE));
    }

    private void checkForMatchingRecipe() {
        if (this.needsRecipeRestore) {
            return;
        }
        if (level == null || level.isClientSide() || this.isWorking() || this.hasOutput()) {
            return;
        }
        Optional<RecipeHolder<FreezerRecipe>> found = this.freezerRecipes().stream()
                .filter(holder -> holder.value().matches(new FreezerInput(this.tank, this.inputInventory.getStacks()), level))
                .findFirst();
        RecipeHolder<FreezerRecipe> oldCached = this.cachedRecipe;
        this.cachedRecipe = found.orElse(null);
        if (this.cachedRecipe != null && oldCached == null && this.canAutoStart()) {
            this.autoStartCrafting();
        }
    }

    private boolean canAutoStart() {
        BlockState state = this.getBlockState();
        return !this.isWorking() && !state.getValue(FreezerBlock.OPEN) && this.outputCount == 0;
    }

    private void autoStartCrafting() {
        this.startCraftingAndUpdateState();
    }

    /** 官方 1.2.0：虚拟 BE（装置）用——按当前罐/槽内容重建配方缓存。 */
    public boolean refreshRecipeCache() {
        if (level != null && !level.isClientSide()) {
            Optional<RecipeHolder<FreezerRecipe>> found = this.freezerRecipes().stream()
                    .filter(holder -> !this.tank.getResource().isBlank()
                            && holder.value().matches(new FreezerInput(this.tank, this.inputInventory.getStacks()), level))
                    .findFirst();
            this.cachedRecipe = found.orElse(null);
            return this.cachedRecipe != null;
        }
        return false;
    }

    private void restoreRecipe() {
        // 旧存档仅有配方 ID。已有快照时保留开工时的产物和取出条件。
        if (this.recipe == null && this.pendingRecipeId != null) {
            this.recipe = this.freezerRecipes().stream()
                    .filter(holder -> holder.id().identifier().equals(this.pendingRecipeId))
                    .findFirst()
                    .orElse(null);
        }
        if (this.recipe != null && this.unresolvedOutputCount > 0 && !this.hasOutput() && !this.isWorking()) {
            this.outputCount = this.unresolvedOutputCount;
            this.maxOutputCount = this.outputCount;
            this.outputTexture = this.recipe.value().resultTexture();
            this.unresolvedOutputCount = 0;
            this.setChanged();
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
        if (this.recipe == null && (this.hasOutput() || this.isWorking())) {
            this.unresolvedOutputCount = this.outputCount;
            this.progress = 0;
            this.maxProgress = 0;
            this.outputCount = 0;
            this.maxOutputCount = 0;
            this.outputTexture = null;
            if (this.isWorking()) {
                this.level.setBlock(this.worldPosition, this.getBlockState().setValue(FreezerBlock.WORKING, false), 3);
            }
            this.setChanged();
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
        this.checkForMatchingRecipe();
    }

    public boolean tryStartCrafting() {
        if (this.isWorking() || this.hasOutput()) {
            return false;
        }
        if (!this.refreshRecipeCache()) {
            return false;
        }
        this.unresolvedOutputCount = 0;
        this.maxProgress = this.cachedRecipe.value().craftTime();
        this.progress = 0;
        this.recipe = this.cachedRecipe;
        this.pendingRecipeId = null;
        // fluidAmount 以 mB 记，转 Fabric transfer 单位（droplets）
        this.tank.drain(this.cachedRecipe.value().fluidAmount() * (FluidConstants.BUCKET / CustomFluidTank.MB_PER_BUCKET),
                CustomFluidTank.FluidAction.EXECUTE);
        this.clearInputsSilently();
        this.setChanged();
        return true;
    }

    /** 官方 1.2.0：启动成功时一并关盖并进入工作态，供方块交互与红石统一调用 */
    public boolean startCraftingAndUpdateState() {
        if (!this.tryStartCrafting()) {
            return false;
        }
        if (level != null && !level.isClientSide()) {
            BlockState state = this.getBlockState();
            level.setBlock(this.worldPosition, state.setValue(FreezerBlock.OPEN, false).setValue(FreezerBlock.WORKING, true), 3);
        }
        return true;
    }

    private void finishCrafting(BlockState state, Level level, BlockPos pos) {
        if (this.recipe != null) {
            this.outputCount = this.recipe.value().result().count();
            this.maxOutputCount = this.outputCount;
            this.outputTexture = this.recipe.value().resultTexture();
        }
        level.setBlock(pos, state.setValue(FreezerBlock.WORKING, false), 3);
        this.setChanged();
        level.sendBlockUpdated(pos, state, this.getBlockState(), 3);
        level.updateNeighbourForOutputSignal(pos, state.getBlock());
        this.checkForMatchingRecipe();
    }

    /** 官方 1.2.0：黑名单拦截 + 创造不消耗 + 带容器物塞入时把容器退还玩家 */
    public boolean insertItem(ItemStack stack, Player player) {
        if (!this.hasOutput() && !this.isWorking() && !stack.isEmpty() && !stack.is(FREEZER_BLACKLIST)) {
            net.minecraft.world.item.Item container = ItemUtils.getContainerItem(stack);
            for (int i = 0; i < 4; i++) {
                if (this.inputInventory.getStackInSlot(i).isEmpty()) {
                    this.inputInventory.setStackInSlot(i, stack.copyWithCount(1));
                    if (!player.isCreative()) {
                        stack.shrink(1);
                    }
                    if (container != net.minecraft.world.item.Items.AIR) {
                        ItemUtils.giveItemToPlayer(player, new net.minecraft.world.item.ItemStack(container));
                    }
                    return true;
                }
            }
            return false;
        }
        return false;
    }

    /** 官方 1.2.0：空手取最上层输入；持对应容器物时按容器数量取出（need_item 提示） */
    public boolean extractItem(Player player, ItemStack held) {
        if (this.isWorking()) {
            return false;
        }
        int index = -1;
        for (int i = 3; i >= 0; i--) {
            if (!this.inputInventory.getStackInSlot(i).isEmpty()) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            return false;
        }
        ItemStack stack = this.inputInventory.getStackInSlot(index);
        net.minecraft.world.item.Item container = ItemUtils.getContainerItem(stack);
        int extractCount;
        if (container != net.minecraft.world.item.Items.AIR) {
            if (!held.is(container)) {
                if (held.isEmpty()) {
                    player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(
                            "message.kaleidoscope_world_liquor.freezer.need_item",
                            new net.minecraft.world.item.ItemStack(container).getHoverName()));
                }
                return false;
            }
            extractCount = player.isCreative() ? stack.getCount() : Math.min(stack.getCount(), held.getCount());
        } else {
            if (!held.isEmpty()) {
                return false;
            }
            extractCount = stack.getCount();
        }
        if (extractCount <= 0) {
            return false;
        }
        ItemStack extracted = stack.copyWithCount(extractCount);
        if (!ItemUtils.fitsInInventory(player, extracted)) {
            return false;
        }
        if (container != net.minecraft.world.item.Items.AIR && !player.isCreative()) {
            held.shrink(extractCount);
        }
        ItemStack remaining = stack.copy();
        remaining.shrink(extractCount);
        this.inputInventory.setStackInSlot(index, remaining.isEmpty() ? ItemStack.EMPTY : remaining);
        ItemUtils.giveItemToPlayer(player, extracted);
        return true;
    }

    public void extractItem(Player player) {
        this.extractItem(player, ItemStack.EMPTY);
    }

    public boolean hasOutput() {
        return this.outputCount > 0;
    }

    public int getComparatorSignal() {
        int signal = 0;
        if (!this.tank.isResourceBlank() && this.tank.getFluidAmountMb() > 0) {
            signal += 2;
        }
        for (int i = 0; i < 4; i++) {
            if (!this.inputInventory.getStackInSlot(i).isEmpty()) {
                signal++;
            }
        }
        if (this.outputCount > 0) {
            signal += this.outputCount;
        } else if (this.isWorking() && this.recipe != null) {
            signal += this.recipe.value().result().count();
        }
        return Math.min(15, signal);
    }

    public boolean isRedstonePowered() {
        return this.redstonePowered;
    }

    public void setRedstonePowered(boolean redstonePowered) {
        if (this.redstonePowered != redstonePowered) {
            this.redstonePowered = redstonePowered;
            this.setChanged();
        }
    }

    public boolean hasMatchingRecipe() {
        return this.cachedRecipe != null;
    }

    public boolean isWorking() {
        return this.getBlockState().getValue(FreezerBlock.WORKING);
    }

    public boolean extractOutput(Player player, InteractionHand hand) {
        if (this.outputCount > 0 && this.recipe != null) {
            ItemStack held = player.getItemInHand(hand);
            FreezerRecipe r = this.recipe.value();
            if (!r.canExtract(held)) {
                // 照 1.21.1 范式：提示需要手持的物品名（波奇布丁 → 碗）
                net.minecraft.world.item.crafting.Ingredient condition = r.carrier().orElse(null);
                ItemStack displayStack = condition != null
                        ? condition.items().findFirst().map(h -> new ItemStack(h.value())).orElse(ItemStack.EMPTY)
                        : ItemStack.EMPTY;
                net.minecraft.network.chat.Component displayName = !displayStack.isEmpty()
                        ? displayStack.getHoverName()
                        : net.minecraft.network.chat.Component.literal("?");
                player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(
                        "message.kaleidoscope_world_liquor.freezer.need_item", displayName));
                return false;
            }
            ItemStack result = r.result().create();
            result.setCount(1);
            // extract_condition 非空（波奇布丁）：消耗手持碗；创造不消耗（清单 36）
            if (r.carrier().isPresent() && !player.isCreative()) {
                held.shrink(1);
                if (held.isEmpty()) {
                    player.setItemInHand(hand, result);
                } else {
                    player.setItemInHand(hand, held);
                    if (!player.getInventory().add(result)) {
                        player.drop(result, false, net.minecraft.util.Prediction.PREDICTED);
                    }
                }
            } else if (!player.getInventory().add(result)) {
                player.drop(result, false, net.minecraft.util.Prediction.PREDICTED);
            }
            this.outputCount--;
            this.onOutputChanged();
            return true;
        }
        return false;
    }

    private void onOutputChanged() {
        this.setChanged();
        if (level != null) {
            level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
            level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
        }
        this.checkForMatchingRecipe();
    }

    public int getProgress() {
        return this.progress;
    }

    public int getMaxProgress() {
        return this.maxProgress;
    }

    public int getOutputCount() {
        return this.outputCount;
    }

    /** 官方 1.1.11：本次产出的总量（渲染器算成品贴图高度用）。 */
    public int getMaxOutputCount() {
        return this.maxOutputCount;
    }

    @Nullable
    public Identifier getOutputTexture() {
        return this.outputTexture;
    }

    // 供 Ponder 讲解场景演示用（官方同名类的冰柜场景同样直接改方块实体状态）
    public void setProgress(int progress) {
        this.progress = progress;
    }

    public void setMaxProgress(int maxProgress) {
        this.maxProgress = maxProgress;
    }

    public void setOutputCount(int outputCount) {
        this.outputCount = outputCount;
    }

    public void setMaxOutputCount(int maxOutputCount) {
        this.maxOutputCount = maxOutputCount;
    }

    public void setOutputTexture(@Nullable Identifier outputTexture) {
        this.outputTexture = outputTexture;
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput valueOutput) {
        super.saveAdditional(valueOutput);
        this.tank.writeToNBT(valueOutput.child(TANK));
        this.inputInventory.serialize(valueOutput.child(INVENTORY));
        valueOutput.putInt(PROGRESS, this.progress);
        valueOutput.putInt(MAX_PROGRESS, this.maxProgress);
        valueOutput.putInt(OUTPUT_COUNT, this.outputCount);
        if (this.unresolvedOutputCount > 0) {
            valueOutput.putInt("UnresolvedOutputCount", this.unresolvedOutputCount);
        }
        valueOutput.putInt(MAX_OUTPUT_COUNT, this.maxOutputCount);
        valueOutput.putBoolean(REDSTONE_POWERED, this.redstonePowered);
        if (this.outputTexture != null) {
            valueOutput.putString(OUTPUT_TEXTURE, this.outputTexture.toString());
        }
        if (this.recipe != null) {
            if (this.hasOutput() || this.isWorking()) {
                valueOutput.store("BatchRecipe", FreezerRecipeSerializer.CODEC.codec(), this.recipe.value());
            }
            valueOutput.putString(RECIPE_ID, this.recipe.id().identifier().toString());
        } else if (this.pendingRecipeId != null) {
            valueOutput.putString(RECIPE_ID, this.pendingRecipeId.toString());
        }
    }

    @Override
    protected void loadAdditional(@NotNull ValueInput valueInput) {
        super.loadAdditional(valueInput);
        this.needsRecipeRestore = true;
        this.unresolvedOutputCount = valueInput.getIntOr("UnresolvedOutputCount", 0);
        this.cachedRecipe = null;
        valueInput.child(TANK).ifPresent(this.tank::readFromNBT);
        valueInput.child(INVENTORY).ifPresent(this.inputInventory::deserializeNBT);
        this.progress = valueInput.getIntOr(PROGRESS, 0);
        this.maxProgress = valueInput.getIntOr(MAX_PROGRESS, 0);
        this.outputCount = valueInput.getIntOr(OUTPUT_COUNT, 0);
        this.maxOutputCount = valueInput.getIntOr(MAX_OUTPUT_COUNT, 0);
        this.redstonePowered = valueInput.getBooleanOr(REDSTONE_POWERED, false);
        if (valueInput.contains(OUTPUT_TEXTURE)) {
            this.outputTexture = Identifier.tryParse(valueInput.getString(OUTPUT_TEXTURE).orElse(""));
        } else {
            this.outputTexture = null;
        }
        this.pendingRecipeId = valueInput.getString(RECIPE_ID).map(Identifier::tryParse).orElse(null);
        this.recipe = null;
        if (this.pendingRecipeId != null) {
            var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, this.pendingRecipeId);
            this.recipe = valueInput.read("BatchRecipe", FreezerRecipeSerializer.CODEC.codec())
                    .map(batch -> new RecipeHolder<>(key, batch)).orElse(null);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide() && !this.hasOutput() && !this.isWorking()) {
            Containers.dropContents(level, pos, this.inputInventory.getStacks());
        }
    }

    // ================= Fabric Transfer API 流体槽（清单 35：原版经 capability 暴露给管道） =================

    /** 在主初始化中调用一次：任意侧面暴露 tank（工作中不阻断外部抽取，与 1.20.1 外部访问一致） */
    public static void registerStorage() {
        ItemStorage.SIDED.registerForBlockEntity(
                (FreezerBlockEntity be, Direction side) -> side == Direction.DOWN ? be.outputStorage : be.inputStorage,
                ModBlockEntities.FREEZER_BE);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (FreezerBlockEntity be, Direction side) -> be.tank,
                ModBlockEntities.FREEZER_BE);
    }
}
