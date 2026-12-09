package com.deluxefood.events;

import com.deluxefood.DeluxeFood;
import com.deluxefood.ai.FlavorClassifier;
import com.deluxefood.data.FoodRegistry;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;

@EventBusSubscriber(modid = DeluxeFood.MODID, bus = EventBusSubscriber.Bus.GAME)
public class WorldEventHandler {

    @SubscribeEvent
    public static void onWorldLoad(LevelEvent.Load event) {
        // Only run on server side and for the overworld
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            if (serverLevel.dimension() == ServerLevel.OVERWORLD) {
                DeluxeFood.LOGGER.info("World loaded, initializing DeluxeFood systems...");

                // Initialize the AI classifier
                FlavorClassifier.initialize();

                // Scan all food items
                FoodRegistry.scanAllFoods();
            }
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            if (serverLevel.dimension() == ServerLevel.OVERWORLD) {
                DeluxeFood.LOGGER.info("World unloading, cleaning up DeluxeFood systems...");
                FlavorClassifier.shutdown();
            }
        }
    }
}
