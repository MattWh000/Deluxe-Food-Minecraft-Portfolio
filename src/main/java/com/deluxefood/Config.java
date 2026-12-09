package com.deluxefood;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.deluxefood.ai.AINameGenerator;
import com.deluxefood.ai.FlavorClassifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

// An example config class. This is not required, but it's a good idea to have one to keep your config organized.
// Demonstrates how to use Neo's config APIs
@EventBusSubscriber(modid = DeluxeFood.MODID, bus = EventBusSubscriber.Bus.MOD)
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue LOG_DIRT_BLOCK = BUILDER
            .comment("Whether to log the dirt block on common setup")
            .define("logDirtBlock", true);

    public static final ModConfigSpec.IntValue MAGIC_NUMBER = BUILDER
            .comment("A magic number")
            .defineInRange("magicNumber", 42, 0, Integer.MAX_VALUE);

    public static final ModConfigSpec.ConfigValue<String> MAGIC_NUMBER_INTRODUCTION = BUILDER
            .comment("What you want the introduction message to be for the magic number")
            .define("magicNumberIntroduction", "The magic number is... ");

    // a list of strings that are treated as resource locations for items
    public static final ModConfigSpec.ConfigValue<List<? extends String>> ITEM_STRINGS = BUILDER
            .comment("A list of items to log on common setup.")
            .defineListAllowEmpty("items", List.of("minecraft:iron_ingot"), () -> "", Config::validateItemName);

    // AI API Configuration
    public static final ModConfigSpec.ConfigValue<String> HUGGINGFACE_API_KEY = BUILDER
            .comment("Hugging Face API key for AI-generated dish names",
                    "Get a free API key at https://huggingface.co/settings/tokens",
                    "Leave empty to use fallback naming system")
            .define("huggingfaceApiKey", "");

    static final ModConfigSpec SPEC = BUILDER.build();

    private static boolean validateItemName(final Object obj) {
        return obj instanceof String itemName && BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(itemName));
    }

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {
        // Load API key when config is loaded or reloaded
        String apiKey = HUGGINGFACE_API_KEY.get();
        if (apiKey != null && !apiKey.isEmpty()) {
            AINameGenerator.setApiKey(apiKey);
            FlavorClassifier.setApiKey(apiKey);
            DeluxeFood.LOGGER.info("Hugging Face API key configured for AI features (dish names & flavor classification)");
        } else {
            DeluxeFood.LOGGER.info("No API key configured - using fallback systems");
        }

        // Initialize caches
        AINameGenerator.initialize();
        FlavorClassifier.initialize();
    }
}
