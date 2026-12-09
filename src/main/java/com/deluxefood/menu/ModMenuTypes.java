package com.deluxefood.menu;

import com.deluxefood.DeluxeFood;
import com.deluxefood.block.entity.FoodCombinerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, DeluxeFood.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<FoodCombinerMenu>> FOOD_COMBINER =
            MENU_TYPES.register("food_combiner", () ->
                    IMenuTypeExtension.create((windowId, inv, data) -> {
                        BlockPos pos = data.readBlockPos();
                        BlockEntity blockEntity = inv.player.level().getBlockEntity(pos);
                        Container container = blockEntity instanceof FoodCombinerBlockEntity ?
                                (Container) blockEntity : new SimpleContainer(FoodCombinerBlockEntity.TOTAL_SLOTS);
                        return new FoodCombinerMenu(windowId, inv, container, pos);
                    }));
}
