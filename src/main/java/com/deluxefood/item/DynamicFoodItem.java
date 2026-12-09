package com.deluxefood.item;

import com.deluxefood.flavor.FlavorProfile;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class DynamicFoodItem extends Item {

    public DynamicFoodItem(Properties properties) {
        super(properties);
    }

    @Override
    public FoodProperties getFoodProperties(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        // Check if this item has custom nutrition/saturation stored in NBT
        int customNutrition = DynamicFoodData.getNutrition(stack);
        float customSaturation = DynamicFoodData.getSaturation(stack);

        // If custom values exist, create dynamic FoodProperties
        if (customNutrition > 0) {
            return new FoodProperties.Builder()
                    .nutrition(customNutrition)
                    .saturationModifier(customSaturation)
                    .build();
        }

        // Otherwise, fall back to the default static properties
        return super.getFoodProperties(stack, entity);
    }

    @Override
    public Component getName(ItemStack stack) {
        String customName = DynamicFoodData.getCustomName(stack);
        if (customName != null && !customName.isEmpty()) {
            return Component.literal(customName);
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);

        // Display flavor profile
        FlavorProfile[] flavors = DynamicFoodData.getFlavors(stack);
        if (flavors != null && flavors.length > 0) {
            StringBuilder flavorText = new StringBuilder("Flavors: ");
            for (int i = 0; i < flavors.length; i++) {
                if (i > 0) flavorText.append(", ");
                flavorText.append(flavors[i].getDisplayName());
            }
            tooltipComponents.add(Component.literal(flavorText.toString()).withStyle(style -> style.withColor(0xFFAA00)));
        }

        // Display nutrition info
        int nutrition = DynamicFoodData.getNutrition(stack);
        float saturation = DynamicFoodData.getSaturation(stack);
        if (nutrition > 0) {
            tooltipComponents.add(Component.literal("Nutrition: " + nutrition).withStyle(style -> style.withColor(0x55FF55)));
            tooltipComponents.add(Component.literal("Saturation: " + String.format("%.1f", saturation)).withStyle(style -> style.withColor(0x55FF55)));
        }

        // Display ingredient count or ingredient names when Shift is held
        int ingredientCount = DynamicFoodData.getIngredientCount(stack);
        if (ingredientCount > 0) {
            if (tooltipFlag.hasShiftDown()) {
                // Show ingredient names when Shift is held
                String[] ingredientNames = DynamicFoodData.getIngredientNames(stack);
                if (ingredientNames != null && ingredientNames.length > 0) {
                    tooltipComponents.add(Component.literal("Ingredients:").withStyle(style -> style.withColor(0xAAAAAA)));
                    for (String ingredientName : ingredientNames) {
                        // Capitalize first letter of each ingredient
                        String displayName = ingredientName.substring(0, 1).toUpperCase() + ingredientName.substring(1);
                        tooltipComponents.add(Component.literal("  - " + displayName).withStyle(style -> style.withColor(0xCCCCCC)));
                    }
                } else {
                    tooltipComponents.add(Component.literal("Made from " + ingredientCount + " ingredients").withStyle(style -> style.withColor(0xAAAAAA)));
                }
            } else {
                // Show ingredient count and hint to hold Shift
                tooltipComponents.add(Component.literal("Made from " + ingredientCount + " ingredients").withStyle(style -> style.withColor(0xAAAAAA)));
                tooltipComponents.add(Component.literal("(Hold Shift for details)").withStyle(style -> style.withColor(0x888888).withItalic(true)));
            }
        }
    }
}
