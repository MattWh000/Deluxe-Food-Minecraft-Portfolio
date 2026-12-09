package com.deluxefood.data;

import com.deluxefood.DeluxeFood;
import com.deluxefood.ai.FlavorClassifier;
import com.deluxefood.flavor.FlavorProfile;
import com.deluxefood.flavor.FoodFlavorData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;

import java.util.HashMap;
import java.util.Map;

public class FoodRegistry {
    private static final Map<ResourceLocation, FoodFlavorData> FOOD_FLAVOR_MAP = new HashMap<>();
    private static boolean scanned = false;

    public static void scanAllFoods() {
        if (scanned) {
            DeluxeFood.LOGGER.info("Food registry already scanned, skipping...");
            return;
        }

        DeluxeFood.LOGGER.info("Starting food registry scan...");

        // First pass: collect all food items and their names
        Map<String, String> itemNamesMap = new HashMap<>(); // key -> name
        Map<String, FoodProperties> foodPropsMap = new HashMap<>(); // key -> properties
        Map<String, ResourceLocation> keyToIdMap = new HashMap<>(); // key -> ResourceLocation

        for (var entry : BuiltInRegistries.ITEM.entrySet()) {
            ResourceLocation itemId = entry.getKey().location();
            Item item = entry.getValue();

            // Skip the DELUXE_FOOD item itself to prevent combining generated foods
            if (itemId.toString().equals("deluxefood:deluxe_food")) {
                continue;
            }

            FoodProperties foodProps = item.components().get(net.minecraft.core.component.DataComponents.FOOD);

            if (foodProps != null) {
                String key = itemId.toString();
                itemNamesMap.put(key, itemId.getPath());
                foodPropsMap.put(key, foodProps);
                keyToIdMap.put(key, itemId);
            }
        }

        DeluxeFood.LOGGER.info("Found {} food items, sending batch classification request...", itemNamesMap.size());

        // Batch classify all foods with a single API call
        Map<String, FlavorProfile> classifications = FlavorClassifier.classifyBatch(itemNamesMap);

        // Second pass: store the results
        int foodCount = 0;
        for (Map.Entry<String, FlavorProfile> classEntry : classifications.entrySet()) {
            String key = classEntry.getKey();
            FlavorProfile flavor = classEntry.getValue();
            ResourceLocation itemId = keyToIdMap.get(key);
            FoodProperties foodProps = foodPropsMap.get(key);

            if (itemId != null && foodProps != null) {
                int nutrition = foodProps.nutrition();
                float saturation = foodProps.saturation();

                FoodFlavorData flavorData = new FoodFlavorData(itemId, flavor, nutrition, saturation);
                FOOD_FLAVOR_MAP.put(itemId, flavorData);

                DeluxeFood.LOGGER.debug("Registered food: {} - Flavor: {}, Nutrition: {}, Saturation: {}",
                        itemId, flavor.getDisplayName(), nutrition, saturation);

                foodCount++;
            }
        }

        scanned = true;
        DeluxeFood.LOGGER.info("Food registry scan complete! Registered {} food items", foodCount);
    }

    public static FoodFlavorData getFoodData(ResourceLocation itemId) {
        return FOOD_FLAVOR_MAP.get(itemId);
    }

    public static Map<ResourceLocation, FoodFlavorData> getAllFoodData() {
        return new HashMap<>(FOOD_FLAVOR_MAP);
    }

    public static boolean isScanned() {
        return scanned;
    }

    public static void reset() {
        FOOD_FLAVOR_MAP.clear();
        scanned = false;
        DeluxeFood.LOGGER.info("Food registry reset");
    }
}
