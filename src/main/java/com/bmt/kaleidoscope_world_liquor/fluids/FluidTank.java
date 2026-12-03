package com.bmt.kaleidoscope_world_liquor.fluids;

import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * Simple fluid tank replacing NeoForge FluidTank for the Fabric port.
 */
public class FluidTank {
   private static final long DROPLETS_PER_MILLIBUCKET = FluidConstants.BUCKET / 1000;

   private final int capacity;
   private Fluid fluid = Fluids.EMPTY;
   private int amount;

   public FluidTank(int capacity) {
      this.capacity = capacity;
   }

   public int getCapacity() {
      return this.capacity;
   }

   public FluidStack getFluid() {
      return this.amount <= 0 ? FluidStack.EMPTY : new FluidStack(this.fluid, this.amount);
   }

   public boolean isEmpty() {
      return this.amount <= 0 || this.fluid == Fluids.EMPTY;
   }

   public int getFluidAmount() {
      return this.amount;
   }

   public FluidStack drain(int maxDrain, boolean simulate) {
      if (maxDrain <= 0 || this.isEmpty()) {
         return FluidStack.EMPTY;
      }

      int drained = Math.min(this.amount, maxDrain);
      FluidStack result = new FluidStack(this.fluid, drained);
      if (!simulate) {
         this.amount -= drained;
         if (this.amount <= 0) {
            this.fluid = Fluids.EMPTY;
         }

         this.onContentsChanged();
      }

      return result;
   }

   public int fill(FluidStack resource, boolean simulate) {
      if (resource == null || resource.isEmpty()) {
         return 0;
      }

      if (!this.isEmpty() && !this.fluid.isSame(resource.getFluid())) {
         return 0;
      }

      int filled = Math.min(resource.getAmount(), this.capacity - this.amount);
      if (filled <= 0) {
         return 0;
      }

      if (!simulate) {
         this.fluid = resource.getFluid();
         this.amount += filled;
         this.onContentsChanged();
      }

      return filled;
   }

   protected void onContentsChanged() {
   }

   public Storage<FluidVariant> asStorage(BooleanSupplier canFill, BooleanSupplier canDrain) {
      return new TransactionalStorage(canFill, canDrain);
   }

   private final class TransactionalStorage extends SnapshotParticipant<FluidStack> implements SingleSlotStorage<FluidVariant> {
      private final BooleanSupplier canFill;
      private final BooleanSupplier canDrain;

      private TransactionalStorage(BooleanSupplier canFill, BooleanSupplier canDrain) {
         this.canFill = canFill;
         this.canDrain = canDrain;
      }

      @Override
      public boolean supportsInsertion() {
         return this.canFill.getAsBoolean();
      }

      @Override
      public boolean supportsExtraction() {
         return this.canDrain.getAsBoolean();
      }

      @Override
      public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
         StoragePreconditions.notBlankNotNegative(resource, maxAmount);
         if (!this.supportsInsertion() || !resource.equals(FluidVariant.of(resource.getFluid()))
               || (!this.isResourceBlank() && !this.getResource().equals(resource))) {
            return 0;
         }
         int inserted = (int) Math.min(maxAmount / DROPLETS_PER_MILLIBUCKET, capacity - amount);
         if (inserted > 0) {
            this.updateSnapshots(transaction);
            fluid = resource.getFluid();
            amount += inserted;
         }
         return inserted * DROPLETS_PER_MILLIBUCKET;
      }

      @Override
      public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
         StoragePreconditions.notBlankNotNegative(resource, maxAmount);
         if (!this.supportsExtraction() || !this.getResource().equals(resource)) {
            return 0;
         }
         int extracted = (int) Math.min(maxAmount / DROPLETS_PER_MILLIBUCKET, amount);
         if (extracted > 0) {
            this.updateSnapshots(transaction);
            amount -= extracted;
            if (amount == 0) {
               fluid = Fluids.EMPTY;
            }
         }
         return extracted * DROPLETS_PER_MILLIBUCKET;
      }

      @Override
      public boolean isResourceBlank() {
         return FluidTank.this.isEmpty();
      }

      @Override
      public FluidVariant getResource() {
         return this.isResourceBlank() ? FluidVariant.blank() : FluidVariant.of(fluid);
      }

      @Override
      public long getAmount() {
         return amount * DROPLETS_PER_MILLIBUCKET;
      }

      @Override
      public long getCapacity() {
         return capacity * DROPLETS_PER_MILLIBUCKET;
      }

      @Override
      protected FluidStack createSnapshot() {
         return FluidTank.this.getFluid();
      }

      @Override
      protected void readSnapshot(FluidStack snapshot) {
         fluid = snapshot.getFluid();
         amount = snapshot.getAmount();
      }

      @Override
      protected void onFinalCommit() {
         onContentsChanged();
      }
   }

   public CompoundTag writeToNBT(HolderLookup.Provider registries, CompoundTag tag) {
      if (this.isEmpty()) {
         tag.putString("Fluid", "");
      } else {
         tag.putString("Fluid", net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(this.fluid).toString());
      }

      tag.putInt("Amount", this.amount);
      return tag;
   }

   public void readFromNBT(HolderLookup.Provider registries, CompoundTag tag) {
      String fluidId = tag.getString("Fluid");
      if (fluidId.isEmpty()) {
         this.fluid = Fluids.EMPTY;
      } else {
         Fluid fluid = net.minecraft.core.registries.BuiltInRegistries.FLUID.get(net.minecraft.resources.ResourceLocation.parse(fluidId));
         this.fluid = fluid == null ? Fluids.EMPTY : fluid;
      }

      this.amount = tag.getInt("Amount");
   }
}
