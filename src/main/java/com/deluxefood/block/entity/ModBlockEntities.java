package com.deluxefood.block.entity;

import com.deluxefood.DeluxeFood;
import com.deluxefood.block.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DeluxeFood.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FoodCombinerBlockEntity>> FOOD_COMBINER =
            BLOCK_ENTITIES.register("food_combiner", () ->
                    BlockEntityType.Builder.of(FoodCombinerBlockEntity::new, ModBlocks.FOOD_COMBINER.get()).build(null));
}
