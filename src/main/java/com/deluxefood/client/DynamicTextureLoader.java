package com.deluxefood.client;

import com.deluxefood.DeluxeFood;
import com.deluxefood.texture.TextureCache;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.io.ByteArrayInputStream;
import java.io.IOException;

public class DynamicTextureLoader {

    public static void loadDynamicTexture(String textureId) {
        if (textureId == null || textureId.isEmpty()) {
            return;
        }

        byte[] textureData = TextureCache.getTexture(textureId);
        if (textureData == null) {
            DeluxeFood.LOGGER.warn("No cached texture found for ID: {}", textureId);
            return;
        }

        try {
            // Load the image data
            NativeImage image = NativeImage.read(new ByteArrayInputStream(textureData));

            // Create dynamic texture
            DynamicTexture dynamicTexture = new DynamicTexture(image);

            // Register with Minecraft's texture manager
            ResourceLocation resourceLocation = TextureCache.getOrRegisterTexture(textureId);
            Minecraft.getInstance().getTextureManager().register(resourceLocation, dynamicTexture);

            DeluxeFood.LOGGER.debug("Loaded dynamic texture: {}", resourceLocation);
        } catch (IOException e) {
            DeluxeFood.LOGGER.error("Failed to load dynamic texture: {}", textureId, e);
        }
    }

    public static void preloadAllTextures() {
        // Load all cached textures on client startup
        try {
            java.nio.file.Files.walk(TextureCache.getCacheDir())
                    .filter(java.nio.file.Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".png"))
                    .forEach(path -> {
                        String fileName = path.getFileName().toString();
                        String textureId = fileName.substring(0, fileName.length() - 4); // Remove .png
                        loadDynamicTexture(textureId);
                    });
            DeluxeFood.LOGGER.info("Preloaded all dynamic textures");
        } catch (IOException e) {
            DeluxeFood.LOGGER.error("Failed to preload textures", e);
        }
    }
}
