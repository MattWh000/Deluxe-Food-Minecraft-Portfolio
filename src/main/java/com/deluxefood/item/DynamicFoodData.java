package com.deluxefood.item;

import com.deluxefood.flavor.FlavorProfile;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public class DynamicFoodData {
    private static final String CUSTOM_NAME_KEY = "CustomFoodName";
    private static final String NUTRITION_KEY = "Nutrition";
    private static final String SATURATION_KEY = "Saturation";
    private static final String FLAVORS_KEY = "Flavors";
    private static final String TEXTURE_ID_KEY = "TextureId";
    private static final String INGREDIENT_COUNT_KEY = "IngredientCount";
    private static final String INGREDIENT_NAMES_KEY = "IngredientNames";

    public static void setCustomName(ItemStack stack, String name) {
        CompoundTag tag = getOrCreateTag(stack);
        tag.putString(CUSTOM_NAME_KEY, name);
        updateStack(stack, tag);
    }

    public static String getCustomName(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        return tag != null ? tag.getString(CUSTOM_NAME_KEY) : "";
    }

    public static void setNutrition(ItemStack stack, int nutrition) {
        CompoundTag tag = getOrCreateTag(stack);
        tag.putInt(NUTRITION_KEY, nutrition);
        updateStack(stack, tag);
    }

    public static int getNutrition(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        return tag != null ? tag.getInt(NUTRITION_KEY) : 0;
    }

    public static void setSaturation(ItemStack stack, float saturation) {
        CompoundTag tag = getOrCreateTag(stack);
        tag.putFloat(SATURATION_KEY, saturation);
        updateStack(stack, tag);
    }

    public static float getSaturation(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        return tag != null ? tag.getFloat(SATURATION_KEY) : 0f;
    }

    public static void setFlavors(ItemStack stack, FlavorProfile[] flavors) {
        CompoundTag tag = getOrCreateTag(stack);
        ListTag flavorList = new ListTag();
        for (FlavorProfile flavor : flavors) {
            flavorList.add(StringTag.valueOf(flavor.name()));
        }
        tag.put(FLAVORS_KEY, flavorList);
        updateStack(stack, tag);
    }

    public static FlavorProfile[] getFlavors(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        if (tag != null && tag.contains(FLAVORS_KEY)) {
            ListTag flavorList = tag.getList(FLAVORS_KEY, 8); // 8 = String type
            FlavorProfile[] flavors = new FlavorProfile[flavorList.size()];
            for (int i = 0; i < flavorList.size(); i++) {
                flavors[i] = FlavorProfile.fromString(flavorList.getString(i));
            }
            return flavors;
        }
        return new FlavorProfile[0];
    }

    public static void setTextureId(ItemStack stack, String textureId) {
        CompoundTag tag = getOrCreateTag(stack);
        tag.putString(TEXTURE_ID_KEY, textureId);
        updateStack(stack, tag);
    }

    public static String getTextureId(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        return tag != null ? tag.getString(TEXTURE_ID_KEY) : "";
    }

    public static void setIngredientCount(ItemStack stack, int count) {
        CompoundTag tag = getOrCreateTag(stack);
        tag.putInt(INGREDIENT_COUNT_KEY, count);
        updateStack(stack, tag);
    }

    public static int getIngredientCount(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        return tag != null ? tag.getInt(INGREDIENT_COUNT_KEY) : 0;
    }

    public static void setIngredientNames(ItemStack stack, String[] ingredientNames) {
        CompoundTag tag = getOrCreateTag(stack);
        ListTag namesList = new ListTag();
        for (String name : ingredientNames) {
            namesList.add(StringTag.valueOf(name));
        }
        tag.put(INGREDIENT_NAMES_KEY, namesList);
        updateStack(stack, tag);
    }

    public static String[] getIngredientNames(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        if (tag != null && tag.contains(INGREDIENT_NAMES_KEY)) {
            ListTag namesList = tag.getList(INGREDIENT_NAMES_KEY, 8); // 8 = String type
            String[] names = new String[namesList.size()];
            for (int i = 0; i < namesList.size(); i++) {
                names[i] = namesList.getString(i);
            }
            return names;
        }
        return new String[0];
    }

    private static CompoundTag getTag(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        return customData != null ? customData.copyTag() : null;
    }

    private static CompoundTag getOrCreateTag(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        return customData != null ? customData.copyTag() : new CompoundTag();
    }

    private static void updateStack(ItemStack stack, CompoundTag tag) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }
}
