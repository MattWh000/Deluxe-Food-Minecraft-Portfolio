package com.deluxefood.item;

import com.deluxefood.DeluxeFood;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DeluxeFood.MODID);

    // Dynamic food item - all combined foods use this single item with different NBT data
    public static final DeferredItem<Item> DELUXE_FOOD = ITEMS.register("deluxe_food",
            () -> new DynamicFoodItem(new Item.Properties()
                    .food(new FoodProperties.Builder()
                            .nutrition(4)
                            .saturationModifier(0.3f)
                            .build())
                    .stacksTo(64)));
}
