package com.deluxefood.client;

import com.deluxefood.DeluxeFood;
import com.deluxefood.data.FoodRegistry;
import com.deluxefood.flavor.FlavorProfile;
import com.deluxefood.flavor.FoodFlavorData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = DeluxeFood.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class TooltipHandler {

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();

        // Check if this item is a food item
        if (!stack.has(net.minecraft.core.component.DataComponents.FOOD)) {
            return;
        }

        // Get the item's resource location
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());

        // Get the flavor data from the registry
        FoodFlavorData flavorData = FoodRegistry.getFoodData(itemId);

        if (flavorData != null) {
            FlavorProfile flavor = flavorData.getFlavorProfile();

            // Get the color for this flavor profile
            ChatFormatting color = getFlavorColor(flavor);

            // Add the flavor to the tooltip
            event.getToolTip().add(Component.literal("Flavor: ")
                    .withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(flavor.getDisplayName())
                            .withStyle(color)));
        }
    }

    private static ChatFormatting getFlavorColor(FlavorProfile flavor) {
        return switch (flavor) {
            case SWEET -> ChatFormatting.LIGHT_PURPLE;  // Purple for sweet
            case SOUR -> ChatFormatting.YELLOW;          // Yellow for sour
            case SALTY -> ChatFormatting.BLUE;           // Blue for salty
            case BITTER -> ChatFormatting.DARK_GREEN;    // Dark green for bitter
            case UMAMI -> ChatFormatting.RED;            // Red for umami (savory)
        };
    }
}
