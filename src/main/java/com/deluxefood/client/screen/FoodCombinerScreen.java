package com.deluxefood.client.screen;

import com.deluxefood.DeluxeFood;
import com.deluxefood.menu.FoodCombinerMenu;
import com.deluxefood.network.CombineFoodPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

public class FoodCombinerScreen extends AbstractContainerScreen<FoodCombinerMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            DeluxeFood.MODID, "textures/gui/food_combiner.png");

    private Button combineButton;

    public FoodCombinerScreen(FoodCombinerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = 166;
        this.imageWidth = 176;
    }

    @Override
    protected void init() {
        super.init();

        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;

        this.combineButton = this.addRenderableWidget(
            Button.builder(Component.literal("Combine Foods"), button -> {
                // Send packet to server to trigger combine
                if (this.menu.getBlockPos() != null) {
                    PacketDistributor.sendToServer(new CombineFoodPacket(this.menu.getBlockPos()));
                }
            })
            .bounds(x + 83, y + 50, 80, 20)
            .build()
        );
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        guiGraphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }
}
