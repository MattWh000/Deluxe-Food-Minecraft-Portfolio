package com.deluxefood.texture;

import com.deluxefood.DeluxeFood;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TextureCache {
    private static final Path CACHE_DIR = Paths.get("deluxefood_textures");
    private static final Map<String, ResourceLocation> textureRegistry = new HashMap<>();

    static {
        try {
            if (!Files.exists(CACHE_DIR)) {
                Files.createDirectories(CACHE_DIR);
                DeluxeFood.LOGGER.info("Created texture cache directory at {}", CACHE_DIR.toAbsolutePath());
            }
        } catch (IOException e) {
            DeluxeFood.LOGGER.error("Failed to create texture cache directory", e);
        }
    }

    public static String cacheTexture(byte[] textureData) {
        try {
            // Generate unique ID for this texture
            String textureId = UUID.randomUUID().toString();
            Path texturePath = CACHE_DIR.resolve(textureId + ".png");

            // Write texture to disk
            Files.write(texturePath, textureData);

            DeluxeFood.LOGGER.info("Cached texture: {}", textureId);
            return textureId;
        } catch (IOException e) {
            DeluxeFood.LOGGER.error("Failed to cache texture", e);
            return null;
        }
    }

    public static byte[] getTexture(String textureId) {
        try {
            Path texturePath = CACHE_DIR.resolve(textureId + ".png");
            if (Files.exists(texturePath)) {
                return Files.readAllBytes(texturePath);
            }
        } catch (IOException e) {
            DeluxeFood.LOGGER.error("Failed to read cached texture: {}", textureId, e);
        }
        return null;
    }

    public static boolean hasTexture(String textureId) {
        if (textureId == null || textureId.isEmpty()) {
            return false;
        }
        Path texturePath = CACHE_DIR.resolve(textureId + ".png");
        return Files.exists(texturePath);
    }

    public static ResourceLocation getOrRegisterTexture(String textureId) {
        if (textureId == null || textureId.isEmpty()) {
            return ResourceLocation.fromNamespaceAndPath(DeluxeFood.MODID, "item/deluxe_food_default");
        }

        // Check if already registered
        if (textureRegistry.containsKey(textureId)) {
            return textureRegistry.get(textureId);
        }

        // Create resource location
        ResourceLocation resourceLocation = ResourceLocation.fromNamespaceAndPath(
                DeluxeFood.MODID,
                "item/dynamic/" + textureId
        );

        textureRegistry.put(textureId, resourceLocation);
        return resourceLocation;
    }

    public static void clearCache() {
        try {
            Files.walk(CACHE_DIR)
                    .filter(Files::isRegularFile)
                    .forEach(path -> {
                        try {
                            Files.delete(path);
                        } catch (IOException e) {
                            DeluxeFood.LOGGER.error("Failed to delete cached texture: {}", path, e);
                        }
                    });
            textureRegistry.clear();
            DeluxeFood.LOGGER.info("Cleared texture cache");
        } catch (IOException e) {
            DeluxeFood.LOGGER.error("Failed to clear texture cache", e);
        }
    }

    public static Path getCacheDir() {
        return CACHE_DIR;
    }
}
