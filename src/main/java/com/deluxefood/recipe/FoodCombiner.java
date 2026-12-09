package com.deluxefood.recipe;

import com.deluxefood.DeluxeFood;
import com.deluxefood.ai.AINameGenerator;
import com.deluxefood.ai.TextureGenerator;
import com.deluxefood.data.FoodRegistry;
import com.deluxefood.flavor.FlavorProfile;
import com.deluxefood.flavor.FoodFlavorData;
import com.deluxefood.item.DynamicFoodData;
import com.deluxefood.item.ModItems;
import com.deluxefood.texture.TextureCache;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class FoodCombiner {

    public static CompletableFuture<ItemStack> combineFood(ItemStack[] inputs) {
        return CompletableFuture.supplyAsync(() -> {
            // Filter out empty stacks, only include food items, and exclude DELUXE_FOOD items
            List<ItemStack> validInputs = new ArrayList<>();
            for (ItemStack stack : inputs) {
                if (!stack.isEmpty() && stack.has(net.minecraft.core.component.DataComponents.FOOD)) {
                    // Exclude DELUXE_FOOD items to prevent combining generated foods
                    ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
                    if (!itemId.toString().equals("deluxefood:deluxe_food")) {
                        validInputs.add(stack);
                    }
                }
            }

            if (validInputs.size() < 2) {
                DeluxeFood.LOGGER.warn("Not enough valid food items to combine: {}", validInputs.size());
                return ItemStack.EMPTY;
            }

            DeluxeFood.LOGGER.info("Combining {} food items", validInputs.size());

            // Calculate combined stats
            int totalNutrition = 0;
            float totalSaturation = 0;
            Map<FlavorProfile, Integer> flavorCounts = new HashMap<>();
            List<String> ingredientNames = new ArrayList<>();
            List<byte[]> ingredientTextures = new ArrayList<>();

            for (ItemStack stack : validInputs) {
                ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
                FoodFlavorData flavorData = FoodRegistry.getFoodData(itemId);

                if (flavorData != null) {
                    totalNutrition += flavorData.getNutrition();
                    totalSaturation += flavorData.getSaturation();

                    FlavorProfile flavor = flavorData.getFlavorProfile();
                    flavorCounts.put(flavor, flavorCounts.getOrDefault(flavor, 0) + 1);

                    ingredientNames.add(itemId.getPath().replace("_", " "));
                    // TODO: Extract actual item textures
                } else {
                    DeluxeFood.LOGGER.warn("No flavor data found for item: {}", itemId);
                }
            }

            // Apply diminishing returns to prevent overpowered foods
            // Formula: average * (1 + bonus_multiplier * sqrt(count - 1))
            // This gives a bonus for combining but with diminishing returns
            int ingredientCount = validInputs.size();
            float avgNutrition = (float) totalNutrition / ingredientCount;
            float avgSaturation = totalSaturation / ingredientCount;

            float bonusMultiplier = 0.3f; // 30% bonus per additional ingredient with diminishing returns
            float scalingFactor = 1 + (bonusMultiplier * (float) Math.sqrt(ingredientCount - 1));

            totalNutrition = Math.round(avgNutrition * scalingFactor);
            totalSaturation = avgSaturation * scalingFactor;

            // Get dominant flavors (top 3)
            List<FlavorProfile> dominantFlavors = flavorCounts.entrySet().stream()
                    .sorted(Map.Entry.<FlavorProfile, Integer>comparingByValue().reversed())
                    .limit(3)
                    .map(Map.Entry::getKey)
                    .toList();

            // Generate fallback name (in case AI fails)
            String fallbackName = generateFoodName(dominantFlavors, ingredientNames);

            // Create output item with fallback name initially
            ItemStack output = new ItemStack(ModItems.DELUXE_FOOD.get());
            DynamicFoodData.setCustomName(output, fallbackName);
            DynamicFoodData.setNutrition(output, totalNutrition);
            DynamicFoodData.setSaturation(output, totalSaturation);
            DynamicFoodData.setFlavors(output, dominantFlavors.toArray(new FlavorProfile[0]));
            DynamicFoodData.setIngredientCount(output, validInputs.size());
            DynamicFoodData.setIngredientNames(output, ingredientNames.toArray(new String[0]));

            DeluxeFood.LOGGER.info("Created combined food with fallback name: {} (Nutrition: {}, Saturation: {}, Flavors: {})",
                    fallbackName, totalNutrition, totalSaturation, dominantFlavors.size());

            // Try to generate AI name asynchronously using OkHttp
            String[] flavorStrings = dominantFlavors.stream()
                    .map(FlavorProfile::getDisplayName)
                    .toArray(String[]::new);

            final ItemStack finalOutput = output;
            final String finalFallbackName = fallbackName;

            AINameGenerator.generateDishName(ingredientNames.toArray(new String[0]), flavorStrings)
                    .thenAccept(aiName -> {
                        if (aiName != null && !aiName.isEmpty()) {
                            DynamicFoodData.setCustomName(finalOutput, aiName);
                            DeluxeFood.LOGGER.info("Updated dish name from '{}' to AI-generated '{}'", finalFallbackName, aiName);
                        } else {
                            DeluxeFood.LOGGER.debug("AI name generation failed, keeping fallback name");
                        }
                    });

            return output;
        }).thenCompose(output -> {
            if (output.isEmpty()) {
                return CompletableFuture.completedFuture(output);
            }

            // Generate texture asynchronously
            List<String> ingredientNames = new ArrayList<>();
            for (ItemStack stack : inputs) {
                if (!stack.isEmpty()) {
                    ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
                    ingredientNames.add(itemId.getPath().replace("_", " "));
                }
            }

            String foodName = DynamicFoodData.getCustomName(output);
            return TextureGenerator.generateTexture(
                    foodName,
                    ingredientNames.toArray(new String[0]),
                    new byte[0][] // Empty for now, would need actual texture extraction
            ).thenApply(textureData -> {
                if (textureData != null && textureData.length > 0) {
                    String textureId = TextureCache.cacheTexture(textureData);
                    if (textureId != null) {
                        DynamicFoodData.setTextureId(output, textureId);
                        DeluxeFood.LOGGER.info("Generated and cached texture: {}", textureId);
                    }
                }
                return output;
            });
        });
    }

    private static String generateFoodName(List<FlavorProfile> flavors, List<String> ingredients) {
        StringBuilder name = new StringBuilder();

        // Add flavor descriptors
        if (!flavors.isEmpty()) {
            if (flavors.size() == 1) {
                name.append(flavors.get(0).getDisplayName()).append(" ");
            } else if (flavors.size() == 2) {
                name.append(flavors.get(0).getDisplayName())
                        .append("-")
                        .append(flavors.get(1).getDisplayName())
                        .append(" ");
            } else {
                name.append("Complex ");
            }
        }

        // Add ingredient-based name
        if (ingredients.size() == 1) {
            name.append(capitalizeFirst(ingredients.get(0)));
        } else if (ingredients.size() == 2) {
            name.append(capitalizeFirst(ingredients.get(0)))
                    .append(" & ")
                    .append(capitalizeFirst(ingredients.get(1)));
        } else if (ingredients.size() == 3) {
            name.append(capitalizeFirst(ingredients.get(0)))
                    .append(", ")
                    .append(capitalizeFirst(ingredients.get(1)))
                    .append(" & ")
                    .append(capitalizeFirst(ingredients.get(2)));
        } else {
            // For 4+ ingredients, show first two and indicate more
            name.append(capitalizeFirst(ingredients.get(0)))
                    .append(", ")
                    .append(capitalizeFirst(ingredients.get(1)))
                    .append(" & More");
        }

        // Add suffix
        name.append(" Delicacy");

        return name.toString();
    }

    private static String capitalizeFirst(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }
}
