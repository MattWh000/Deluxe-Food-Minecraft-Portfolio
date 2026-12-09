package com.deluxefood.client;

import com.deluxefood.DeluxeFood;
import com.deluxefood.client.screen.FoodCombinerScreen;
import com.deluxefood.menu.ModMenuTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = DeluxeFood.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        // Register the screen for the Food Combiner menu
        event.register(ModMenuTypes.FOOD_COMBINER.get(), FoodCombinerScreen::new);
        DeluxeFood.LOGGER.info("Food Combiner screen registered");
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            // Preload cached textures
            DynamicTextureLoader.preloadAllTextures();
            DeluxeFood.LOGGER.info("Dynamic textures preloaded");
        });
    }
}
