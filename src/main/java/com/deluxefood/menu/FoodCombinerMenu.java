package com.deluxefood.menu;

import com.deluxefood.block.entity.FoodCombinerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class FoodCombinerMenu extends AbstractContainerMenu {
    private final Container container;
    private final BlockPos blockPos;

    public FoodCombinerMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(FoodCombinerBlockEntity.TOTAL_SLOTS), BlockPos.ZERO);
    }

    public FoodCombinerMenu(int containerId, Inventory playerInventory, Container container, BlockPos blockPos) {
        super(ModMenuTypes.FOOD_COMBINER.get(), containerId);
        this.container = container;
        this.blockPos = blockPos;

        checkContainerSize(container, FoodCombinerBlockEntity.TOTAL_SLOTS);
        container.startOpen(playerInventory.player);

        // Input slots (5 slots in a row)
        for (int i = 0; i < FoodCombinerBlockEntity.INPUT_SLOTS; i++) {
            this.addSlot(new Slot(container, i, 26 + i * 18, 18));
        }

        // Output slot
        this.addSlot(new OutputSlot(container, FoodCombinerBlockEntity.OUTPUT_SLOT, 134, 18));

        // Player inventory
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }

        // Player hotbar
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot != null && slot.hasItem()) {
            ItemStack slotStack = slot.getItem();
            itemstack = slotStack.copy();

            if (index == FoodCombinerBlockEntity.OUTPUT_SLOT) {
                // Moving from output slot
                if (!this.moveItemStackTo(slotStack, 6, 42, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(slotStack, itemstack);
            } else if (index < FoodCombinerBlockEntity.TOTAL_SLOTS) {
                // Moving from input slots
                if (!this.moveItemStackTo(slotStack, 6, 42, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                // Moving from player inventory to input slots
                if (!this.moveItemStackTo(slotStack, 0, FoodCombinerBlockEntity.INPUT_SLOTS, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (slotStack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (slotStack.getCount() == itemstack.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTake(player, slotStack);
        }

        return itemstack;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.container.stopOpen(player);
    }

    public BlockPos getBlockPos() {
        return this.blockPos;
    }

    private static class OutputSlot extends Slot {
        public OutputSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false; // Output slot cannot accept items
        }
    }
}
