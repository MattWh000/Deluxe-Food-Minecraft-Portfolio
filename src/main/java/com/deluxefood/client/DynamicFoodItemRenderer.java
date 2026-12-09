package com.deluxefood.client;

import com.deluxefood.item.DynamicFoodData;
import com.deluxefood.texture.TextureCache;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public class DynamicFoodItemRenderer {

    public static void setupItemProperties() {
        // Register property override to dynamically change texture based on NBT
        // This is called during client setup
    }

    public static ResourceLocation getTextureForStack(ItemStack stack) {
        String textureId = DynamicFoodData.getTextureId(stack);
        if (textureId != null && !textureId.isEmpty() && TextureCache.hasTexture(textureId)) {
            // Ensure texture is loaded
            DynamicTextureLoader.loadDynamicTexture(textureId);
            return TextureCache.getOrRegisterTexture(textureId);
        }
        return null; // Use default texture
    }
}
