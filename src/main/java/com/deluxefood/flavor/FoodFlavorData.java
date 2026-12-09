package com.deluxefood.flavor;

import net.minecraft.resources.ResourceLocation;

public class FoodFlavorData {
    private final ResourceLocation itemId;
    private final FlavorProfile flavorProfile;
    private final int nutrition;
    private final float saturation;

    public FoodFlavorData(ResourceLocation itemId, FlavorProfile flavorProfile, int nutrition, float saturation) {
        this.itemId = itemId;
        this.flavorProfile = flavorProfile;
        this.nutrition = nutrition;
        this.saturation = saturation;
    }

    public ResourceLocation getItemId() {
        return itemId;
    }

    public FlavorProfile getFlavorProfile() {
        return flavorProfile;
    }

    public int getNutrition() {
        return nutrition;
    }

    public float getSaturation() {
        return saturation;
    }
}
