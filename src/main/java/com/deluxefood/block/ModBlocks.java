package com.deluxefood.block;

import com.deluxefood.DeluxeFood;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DeluxeFood.MODID);

    public static final DeferredBlock<FoodCombinerBlock> FOOD_COMBINER = BLOCKS.register("food_combiner",
            () -> new FoodCombinerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5f)
                    .sound(SoundType.WOOD)));
}
