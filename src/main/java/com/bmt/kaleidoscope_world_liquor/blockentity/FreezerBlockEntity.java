package com.bmt.kaleidoscope_world_liquor.blockentity;

import com.bmt.kaleidoscope_world_liquor.block.FreezerBlock;
import com.bmt.kaleidoscope_world_liquor.crafting.FreezerInput;
import com.bmt.kaleidoscope_world_liquor.crafting.FreezerRecipe;
import com.bmt.kaleidoscope_world_liquor.init.ModBlockEntities;
import com.bmt.kaleidoscope_world_liquor.init.ModRecipes;
import com.github.ysbbbbbb.kaleidoscopetavern.util.fluids.CustomFluidTank;
import com.github.ysbbbbbb.kaleidoscopetavern.util.neo.ItemStackHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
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

import com.bmt.kaleidoscope_world_liquor.crafting.FreezerRecipeSerializer;
import net.minecraft.world.Containers;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import java.util.List;

public class FreezerBlockEntity extends BaseBlockEntity implements net.minecraft.world.WorldlyContainer {
    private static final String TANK = "Tank";
    private static final String INVENTORY = "Inventory";
    private static final String PROGRESS = "Progress";
    private static final String MAX_PROGRESS = "MaxProgress";
    private static final String OUTPUT_COUNT = "OutputCount";
    private static final String REDSTONE_POWERED = "RedstonePowered";
    private static final String OUTPUT_TEXTURE = "OutputTexture";
    private static final String RECIPE_ID = "RecipeId";

    public final CustomFluidTank tank;
    public final ItemStackHandler inputInventory;

    private int progress = 0;
    private int maxProgress = 0;
    private ItemStack output = ItemStack.EMPTY;
    private static int recipeRevision;
    private int checkedRevision;
    private int legacyCount;
    @Nullable private Identifier missingRecipeId;
    private int missingCount;
    private int missingProgress;
    private boolean redstonePowered;
    private boolean loading;
    private boolean pendingRecipeCheck;
    @Nullable private Identifier recipeId;
    @Nullable private FreezerRecipe recipe;
    @Nullable private Identifier outputTexture;

    public FreezerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FREEZER_BE, pos, state);
        this.tank = new CustomFluidTank(FluidConstants.BUCKET, this::onContentsChanged) {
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
                return !FreezerBlockEntity.this.hasOutput() && !FreezerBlockEntity.this.isWorking() && super.isItemValid(slot, stack);
            }

            @Override
            public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                return !FreezerBlockEntity.this.hasOutput() && !FreezerBlockEntity.this.isWorking()
                        ? super.insertItem(slot, stack, simulate)
                        : stack;
            }
        };
    }

    private void onContentsChanged() {
        if (!loading) {
            setChanged();
            pendingRecipeCheck = true;
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, FreezerBlockEntity be) {
        if (level.isClientSide()) {
            return;
        }
        if (be.pendingRecipeCheck || be.checkedRevision != recipeRevision) {
            be.checkedRevision = recipeRevision;
            be.pendingRecipeCheck = false;
            be.restoreLegacyRecipe();
            if (!be.isWorking() && be.recipe != null && be.output.isEmpty()) {
                state = state.setValue(FreezerBlock.OPEN, false).setValue(FreezerBlock.WORKING, true);
                level.setBlockAndUpdate(pos, state);
            }
            be.refresh();
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
            if (!be.isWorking() && !state.getValue(FreezerBlock.OPEN) && be.tryStartCrafting()) {
                level.setBlockAndUpdate(pos, state.setValue(FreezerBlock.WORKING, true));
                return;
            }
        }
        if (!be.isWorking()) {
            return;
        }
        if (be.recipe == null) {
            be.progress = be.maxProgress = 0;
            be.pendingRecipeCheck = true;
            level.setBlockAndUpdate(pos, state.setValue(FreezerBlock.WORKING, false));
            be.refresh();
            return;
        }
        if (++be.progress >= be.maxProgress) {
            be.output = be.recipe.result().copy();
            be.outputTexture = be.recipe.resultTexture();
            level.setBlockAndUpdate(pos, state.setValue(FreezerBlock.WORKING, false));
            be.refresh();
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
        } else if (be.progress % 20 == 0) {
            be.refresh();
        }
    }

    private List<RecipeHolder<FreezerRecipe>> freezerRecipes() {
        return List.copyOf(level.recipeAccess().getSynchronizedRecipes().getAllOfType(ModRecipes.FREEZER_RECIPE_TYPE));
    }

    // Legacy saves only contain the recipe id and remaining count. Resolve after chunk load.
    private void restoreLegacyRecipe() {
        if (recipe == null && recipeId != null && (legacyCount > 0 || isWorking())) {
            for (var holder : freezerRecipes()) {
                if (holder.id().identifier().equals(recipeId)) {
                    recipe = holder.value();
                    break;
                }
            }
        }
        // Keep unresolved pre-snapshot batches out of the live slots until the pack returns.
        if (recipe == null && recipeId != null && (legacyCount > 0 || isWorking())) {
            missingRecipeId = recipeId;
            missingCount = legacyCount;
            missingProgress = progress;
        }
        if (legacyCount > 0 && recipe != null) {
            output = recipe.result().copyWithCount(legacyCount);
            outputTexture = recipe.resultTexture();
        }
        legacyCount = 0;
        if (recipe == null || (!isWorking() && output.isEmpty())) {
            recipeId = null;
            recipe = null;
            outputTexture = null;
            progress = maxProgress = 0;
        }
        if (missingRecipeId != null && recipe == null && !isWorking()) {
            for (var holder : freezerRecipes()) {
                if (holder.id().identifier().equals(missingRecipeId)) {
                    recipeId = missingRecipeId;
                    recipe = holder.value();
                    if (missingCount > 0) {
                        output = recipe.result().copyWithCount(missingCount);
                        outputTexture = recipe.resultTexture();
                    } else {
                        progress = missingProgress;
                        maxProgress = recipe.craftTime();
                    }
                    missingRecipeId = null;
                    break;
                }
            }
        }
    }

    @Nullable
    private RecipeHolder<FreezerRecipe> matchingRecipe() {
        if (level == null || level.isClientSide() || isWorking() || hasOutput()) {
            return null;
        }
        FreezerInput input = new FreezerInput(tank, inputInventory.getStacks());
        for (var holder : freezerRecipes()) {
            if (holder.value().matches(input, level)) {
                return holder;
            }
        }
        return null;
    }

    public boolean tryStartCrafting() {
        var match = matchingRecipe();
        if (match == null) {
            return false;
        }
        long required = match.value().transferAmount();
        if (tank.getFluidAmountTransfer() < required) {
            return false;
        }
        tank.drain(required, CustomFluidTank.FluidAction.EXECUTE);
        for (int slot = 0; slot < 4; slot++) {
            inputInventory.extractItem(slot, 1, false);
        }
        recipe = match.value();
        recipeId = match.id().identifier();
        maxProgress = recipe.craftTime();
        progress = 0;
        setChanged();
        return true;
    }

    public boolean insertItem(ItemStack stack) {
        if (!this.hasOutput() && !this.isWorking()) {
            for (int i = 0; i < 4; i++) {
                if (this.inputInventory.getStackInSlot(i).isEmpty()) {
                    this.inputInventory.setStackInSlot(i, stack.copyWithCount(1));
                    stack.shrink(1);
                    return true;
                }
            }
        }
        return false;
    }

    public boolean extractItem(Player player) {
        for (int i = 3; i >= 0; i--) {
            ItemStack taken = inputInventory.extractItem(i, 1, false);
            if (!taken.isEmpty()) {
                if (!player.getInventory().add(taken)) {
                    player.drop(taken, false);
                }
                return true;
            }
        }
        return false;
    }

    public boolean hasOutput() {
        return getOutputCount() > 0;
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
        if (getOutputCount() > 0) {
            signal += getOutputCount();
        } else if (this.isWorking() && this.recipe != null) {
            signal += this.recipe.result().getCount();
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
        return matchingRecipe() != null;
    }

    public boolean isWorking() {
        return this.getBlockState().getValue(FreezerBlock.WORKING);
    }

    public boolean extractOutput(Player player, InteractionHand hand) {
        if (!output.isEmpty() && this.recipe != null) {
            ItemStack held = player.getItemInHand(hand);
            FreezerRecipe r = this.recipe;
            if (!r.canExtract(held)) {
                // 照 1.21.1 范式：提示需要手持的物品名（波奇布丁 → 碗）
                net.minecraft.world.item.crafting.Ingredient condition = r.extractIngredient().orElse(null);
                ItemStack displayStack = condition != null
                        ? condition.items().findFirst().map(h -> new ItemStack(h.value())).orElse(ItemStack.EMPTY)
                        : ItemStack.EMPTY;
                net.minecraft.network.chat.Component displayName = !displayStack.isEmpty()
                        ? displayStack.getHoverName()
                        : net.minecraft.network.chat.Component.literal("?");
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                        "message.kaleidoscope_world_liquor.freezer.need_item", displayName), true);
                return false;
            }
            ItemStack result = output.copyWithCount(1);
            // extract_condition 非空（波奇布丁）：消耗手持碗；创造不消耗（清单 36）
            if (r.extractIngredient().isPresent() && !player.isCreative()) {
                held.shrink(1);
                if (held.isEmpty()) {
                    player.setItemInHand(hand, result);
                } else {
                    player.setItemInHand(hand, held);
                    if (!player.getInventory().add(result)) {
                        player.drop(result, false);
                    }
                }
            } else if (!player.getInventory().add(result)) {
                player.drop(result, false);
            }
            output.shrink(1);
            this.setChanged();
            level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
            level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
            pendingRecipeCheck = true;
            return true;
        }
        return false;
    }

    public int getProgress() {
        return this.progress;
    }

    public int getMaxProgress() {
        return this.maxProgress;
    }

    public int getOutputCount() {
        return output.isEmpty() ? legacyCount : output.getCount();
    }

    @Nullable
    public Identifier getOutputTexture() {
        return this.outputTexture;
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput valueOutput) {
        super.saveAdditional(valueOutput);
        this.tank.writeToNBT(valueOutput.child(TANK));
        this.inputInventory.serialize(valueOutput.child(INVENTORY));
        valueOutput.putInt(PROGRESS, this.progress);
        valueOutput.putInt(MAX_PROGRESS, this.maxProgress);
        valueOutput.putInt(OUTPUT_COUNT, getOutputCount());
        valueOutput.putBoolean(REDSTONE_POWERED, this.redstonePowered);
        if (this.outputTexture != null) {
            valueOutput.putString(OUTPUT_TEXTURE, this.outputTexture.toString());
        }
        if (missingRecipeId != null) {
            valueOutput.putString("MissingRecipeId", missingRecipeId.toString());
            valueOutput.putInt("MissingCount", missingCount);
            valueOutput.putInt("MissingProgress", missingProgress);
        }
        if (recipeId != null && (hasOutput() || isWorking())) {
            valueOutput.putString(RECIPE_ID, recipeId.toString());
            if (recipe != null) {
                valueOutput.store("Batch", FreezerRecipeSerializer.CODEC.codec(), recipe);
            }
        }
    }

    @Override
    protected void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        loading = true;
        try {
            input.child(TANK).ifPresent(tank::readFromNBT);
            input.child(INVENTORY).ifPresent(inputInventory::deserializeNBT);
        } finally {
            loading = false;
        }
        progress = input.getIntOr(PROGRESS, 0);
        maxProgress = input.getIntOr(MAX_PROGRESS, 0);
        legacyCount = Math.max(0, input.getIntOr(OUTPUT_COUNT, 0));
        redstonePowered = input.getBooleanOr(REDSTONE_POWERED, false);
        outputTexture = input.getString(OUTPUT_TEXTURE).map(Identifier::tryParse).orElse(null);
        recipeId = input.getString(RECIPE_ID).map(Identifier::tryParse).orElse(null);
        missingRecipeId = input.getString("MissingRecipeId").map(Identifier::tryParse).orElse(null);
        missingCount = Math.max(0, input.getIntOr("MissingCount", 0));
        missingProgress = Math.max(0, input.getIntOr("MissingProgress", 0));
        recipe = input.read("Batch", FreezerRecipeSerializer.CODEC.codec()).orElse(null);
        output = ItemStack.EMPTY;
        if (recipe != null && legacyCount > 0) {
            output = recipe.result().copyWithCount(legacyCount);
            legacyCount = 0;
        }
        pendingRecipeCheck = true;
    }

    public static final int OUTPUT_SLOT = 4;
    private static final int[] INPUT_SLOTS = {0, 1, 2, 3};
    private static final int[] OUTPUT_SLOT_ARR = {4};

    private boolean canAutomateOutput() {
        return recipe != null && recipe.extractIngredient().isEmpty();
    }

    @Override
    public int[] getSlotsForFace(@NotNull Direction side) {
        // 下方 = 输出虚槽；其余 = 输入槽
        return side == Direction.DOWN ? OUTPUT_SLOT_ARR : INPUT_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, @NotNull ItemStack stack, @Nullable Direction face) {
        if (slot == OUTPUT_SLOT || face == Direction.DOWN) {
            return false;
        }
        return !this.hasOutput() && !this.isWorking() && this.inputInventory.isItemValid(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, @NotNull ItemStack stack, @NotNull Direction face) {
        if (slot != OUTPUT_SLOT || face != Direction.DOWN) {
            return false;
        }
        return canAutomateOutput();
    }

    @Override
    public int getContainerSize() {
        return 5;
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < 4; i++) {
            if (!this.inputInventory.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return !hasOutput();
    }

    @Override
    public @NotNull ItemStack getItem(int slot) {
        if (slot >= 0 && slot < 4) {
            return this.inputInventory.getStackInSlot(slot);
        }
        return slot == OUTPUT_SLOT && canAutomateOutput() ? output : ItemStack.EMPTY;
    }

    @Override
    public @NotNull ItemStack removeItem(int slot, int count) {
        if (slot == OUTPUT_SLOT) {
            if (!canAutomateOutput() || count <= 0 || output.isEmpty()) {
                return ItemStack.EMPTY;
            }
            // Hopper rollback mutates the original stack, or sets it back for the last item.
            ItemStack taken = output.split(count);
            onContentsChanged();
            return taken;
        }
        return this.inputInventory.extractItem(slot, count, false);
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int slot) {
        return removeItem(slot, getItem(slot).getCount());
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        if (slot >= 0 && slot < 4) {
            inputInventory.setStackInSlot(slot, stack);
        } else if (slot == OUTPUT_SLOT && canAutomateOutput()
                && (stack.isEmpty() || ItemStack.isSameItemSameComponents(stack, recipe.result()))) {
            output = stack;
            onContentsChanged();
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level == null || level.isClientSide()) {
            return;
        }
        restoreLegacyRecipe();
        for (int slot = 0; slot < 4; slot++) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), inputInventory.getStackInSlot(slot));
        }
        if (canAutomateOutput()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), output);
        }
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return true;
    }

    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        return slot < 4 && this.canPlaceItemThroughFace(slot, stack, null);
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < 4; i++) {
            this.inputInventory.setStackInSlot(i, ItemStack.EMPTY);
        }
        output = ItemStack.EMPTY;
        legacyCount = 0;
        missingRecipeId = null;
        onContentsChanged();
    }

    // ================= Fabric Transfer API 流体槽（清单 35：原版经 capability 暴露给管道） =================

    /** 在主初始化中调用一次：任意侧面暴露 tank（工作中不阻断外部抽取，与 1.20.1 外部访问一致） */
    public static void registerFluidStorage() {
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) {
                recipeRevision++;
            }
        });
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (FreezerBlockEntity be, Direction side) -> be.tank,
                ModBlockEntities.FREEZER_BE);
    }
}
