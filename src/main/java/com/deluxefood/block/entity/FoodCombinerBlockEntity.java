package com.deluxefood.block.entity;

import com.deluxefood.DeluxeFood;
import com.deluxefood.menu.FoodCombinerMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.MenuProvider;
import org.jetbrains.annotations.Nullable;

public class FoodCombinerBlockEntity extends BlockEntity implements Container, MenuProvider {
    public static final int INPUT_SLOTS = 5;
    public static final int OUTPUT_SLOT = 5;
    public static final int TOTAL_SLOTS = 6;

    private NonNullList<ItemStack> items = NonNullList.withSize(TOTAL_SLOTS, ItemStack.EMPTY);
    private int combineProgress = 0;
    private int maxCombineTime = 40; // 2 seconds (20 ticks per second)
    private boolean isCombining = false;

    public FoodCombinerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FOOD_COMBINER.get(), pos, state);
    }

    // Manual trigger method for the button, starts the combining process
    public void triggerCombine() {
        DeluxeFood.LOGGER.info("triggerCombine called - canCombine: {}, isCombining: {}, progress: {}",
                FoodCombinerLogic.canCombine(this), isCombining, combineProgress);

        // If already combining but stuck, force reset
        if (isCombining && combineProgress >= maxCombineTime) {
            DeluxeFood.LOGGER.warn("Combining was stuck, forcing reset");
            isCombining = false;
            combineProgress = 0;
        }

        if (FoodCombinerLogic.canCombine(this) && !isCombining) {
            isCombining = true;
            combineProgress = 0;
            setChanged();
            DeluxeFood.LOGGER.info("Combine process started!");
        } else if (isCombining) {
            DeluxeFood.LOGGER.warn("Already combining! Progress: {}/{}", combineProgress, maxCombineTime);
        }
    }

    public boolean isCombining() {
        return isCombining;
    }

    public int getCombineProgress() {
        return combineProgress;
    }

    public int getMaxCombineTime() {
        return maxCombineTime;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.deluxefood.food_combiner");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new FoodCombinerMenu(containerId, playerInventory, this, this.worldPosition);
    }

    @Override
    public int getContainerSize() {
        return TOTAL_SLOTS;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(items, slot, amount);
        if (!result.isEmpty()) {
            setChanged();
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putInt("CombineProgress", combineProgress);
        tag.putBoolean("IsCombining", isCombining);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        combineProgress = tag.getInt("CombineProgress");
        isCombining = tag.getBoolean("IsCombining");
    }

    public void dropContents(Level level, BlockPos pos) {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                net.minecraft.world.Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
    }

    private static int tickDebugCounter = 0;

    public static void tick(Level level, BlockPos pos, BlockState state, FoodCombinerBlockEntity blockEntity) {
        if (level.isClientSide) {
            return;
        }

        // Debug: Log every 20 ticks if combining
        tickDebugCounter++;
        if (blockEntity.isCombining && tickDebugCounter % 20 == 0) {
            DeluxeFood.LOGGER.info("TICK DEBUG: isCombining={}, progress={}/{}",
                blockEntity.isCombining, blockEntity.combineProgress, blockEntity.maxCombineTime);
        }

        // If currently combining, progress the timer
        if (blockEntity.isCombining) {
            blockEntity.combineProgress++;

            if (blockEntity.combineProgress == 1) {
                DeluxeFood.LOGGER.info("Combining started, will complete in {} ticks", blockEntity.maxCombineTime);
            }

            // When the timer completes, do the actual combining
            if (blockEntity.combineProgress >= blockEntity.maxCombineTime) {
                DeluxeFood.LOGGER.info("Combine timer complete, executing combination...");
                FoodCombinerLogic.tryCombineFood(blockEntity);
                blockEntity.isCombining = false;
                blockEntity.combineProgress = 0;
                blockEntity.setChanged();
            }
        } else {
            // Reset progress if not combining
            if (blockEntity.combineProgress > 0) {
                blockEntity.combineProgress = 0;
                blockEntity.setChanged();
            }
        }
    }
}
