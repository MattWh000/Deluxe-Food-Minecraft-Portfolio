package com.deluxefood.block.entity;

import com.deluxefood.DeluxeFood;
import com.deluxefood.recipe.FoodCombiner;
import net.minecraft.world.item.ItemStack;

public class FoodCombinerLogic {

    public static void tryCombineFood(FoodCombinerBlockEntity blockEntity) {
        // Check for at least least two food inputs
        int foodCount = 0;
        for (int i = 0; i < FoodCombinerBlockEntity.INPUT_SLOTS; i++) {
            ItemStack stack = blockEntity.getItem(i);
            if (!stack.isEmpty() && stack.has(net.minecraft.core.component.DataComponents.FOOD)) {
                foodCount++;
            }
        }

        if (foodCount < 2) {
            DeluxeFood.LOGGER.info("Not enough food items to combine (need 2, have {})", foodCount);
            return;
        }

        // Check if output slot is empty
        if (!blockEntity.getItem(FoodCombinerBlockEntity.OUTPUT_SLOT).isEmpty()) {
            DeluxeFood.LOGGER.info("Output slot is not empty");
            return;
        }

        DeluxeFood.LOGGER.info("Starting food combination with {} food items", foodCount);

        // Gather all input items
        ItemStack[] inputs = new ItemStack[FoodCombinerBlockEntity.INPUT_SLOTS];
        for (int i = 0; i < FoodCombinerBlockEntity.INPUT_SLOTS; i++) {
            inputs[i] = blockEntity.getItem(i).copy();
        }

        // Combine synchronously on the server thread
        try {
            ItemStack output = FoodCombiner.combineFood(inputs).join();

            if (!output.isEmpty()) {
                DeluxeFood.LOGGER.info("Combination successful, setting output item");

                // Set output in the block entity
                blockEntity.setItem(FoodCombinerBlockEntity.OUTPUT_SLOT, output);

                // Clear input slots
                for (int i = 0; i < FoodCombinerBlockEntity.INPUT_SLOTS; i++) {
                    ItemStack inputStack = blockEntity.getItem(i);
                    if (!inputStack.isEmpty()) {
                        inputStack.shrink(1);
                        if (inputStack.isEmpty()) {
                            blockEntity.setItem(i, ItemStack.EMPTY);
                        }
                    }
                }

                blockEntity.setChanged();
                DeluxeFood.LOGGER.info("Food combination complete! Output: {}", output.getDisplayName().getString());
            } else {
                DeluxeFood.LOGGER.warn("Combination returned empty stack");
            }
        } catch (Exception e) {
            DeluxeFood.LOGGER.error("Failed to combine food", e);
        }
    }

    public static boolean canCombine(FoodCombinerBlockEntity blockEntity) {
        // Check for at least two valid food inputs
        int foodCount = 0;
        for (int i = 0; i < FoodCombinerBlockEntity.INPUT_SLOTS; i++) {
            ItemStack stack = blockEntity.getItem(i);
            if (!stack.isEmpty() && stack.has(net.minecraft.core.component.DataComponents.FOOD)) {
                foodCount++;
            }
        }

        // Need at least 2 food items and empty output slot
        return foodCount >= 2 && blockEntity.getItem(FoodCombinerBlockEntity.OUTPUT_SLOT).isEmpty();
    }
}
