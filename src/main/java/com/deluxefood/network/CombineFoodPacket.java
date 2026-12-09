package com.deluxefood.network;

import com.deluxefood.block.entity.FoodCombinerBlockEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CombineFoodPacket(BlockPos pos) implements CustomPacketPayload {

    public static final Type<CombineFoodPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("deluxefood", "combine_food"));

    public static final StreamCodec<ByteBuf, CombineFoodPacket> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC,
        CombineFoodPacket::pos,
        CombineFoodPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CombineFoodPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer serverPlayer) {
                BlockEntity blockEntity = serverPlayer.level().getBlockEntity(packet.pos());
                if (blockEntity instanceof FoodCombinerBlockEntity combiner) {
                    combiner.triggerCombine();
                }
            }
        });
    }
}
