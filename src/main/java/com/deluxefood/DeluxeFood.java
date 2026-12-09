package com.deluxefood;

import org.slf4j.Logger;

import com.deluxefood.block.ModBlocks;
import com.deluxefood.block.entity.ModBlockEntities;
import com.deluxefood.client.DynamicTextureLoader;
import com.deluxefood.item.ModItems;
import com.deluxefood.menu.ModMenuTypes;
import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(DeluxeFood.MODID)
public class DeluxeFood {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "deluxefood";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    // Create a Deferred Register to hold CreativeModeTabs
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // Creative tab for DeluxeFood
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> DELUXE_FOOD_TAB = CREATIVE_MODE_TABS.register("deluxe_food_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.deluxefood"))
            .withTabsBefore(CreativeModeTabs.FOOD_AND_DRINKS)
            .icon(() -> ModItems.DELUXE_FOOD.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(ModItems.DELUXE_FOOD.get());
                output.accept(ModBlocks.FOOD_COMBINER.get());
            }).build());

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public DeluxeFood(IEventBus modEventBus, ModContainer modContainer) {
        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // Register all deferred registers
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenuTypes.MENU_TYPES.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        // Register block items
        DeferredItem<BlockItem> FOOD_COMBINER_ITEM = ModItems.ITEMS.registerSimpleBlockItem(
                "food_combiner", ModBlocks.FOOD_COMBINER);

        // Register ourselves for server and other game events
        NeoForge.EVENT_BUS.register(this);

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        LOGGER.info("DeluxeFood mod initialized!");
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("DeluxeFood Common Setup");
        LOGGER.info("Dynamic food system with AI-powered flavor classification and texture generation is ready!");
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("DeluxeFood server starting - food registry will be scanned on world load");
    }

    // You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
    @EventBusSubscriber(modid = DeluxeFood.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static class ClientModEvents {
        @SubscribeEvent
        static void onClientSetup(FMLClientSetupEvent event) {
            LOGGER.info("DeluxeFood Client Setup");
            event.enqueueWork(() -> {
                // Preload cached textures
                DynamicTextureLoader.preloadAllTextures();
                LOGGER.info("Dynamic textures preloaded");
            });
        }
    }
}
