package com.oreminedimension.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import com.oreminedimension.ModPayloads;

/**
 * GUI opened by the blue (bound) Beacon Vector on a planet: "Are you sure you want to leave?"
 */
public class LeaveConfirmScreen extends Screen {
    private static final int PANEL_WIDTH = 220;
    private static final int PANEL_HEIGHT = 86;

    private int panelLeft;
    private int panelTop;

    public LeaveConfirmScreen(Component planetName) {
        super(Component.translatable("gui.oremine_dimension.leave.title", planetName));
    }

    @Override
    protected void init() {
        this.panelLeft = (this.width - PANEL_WIDTH) / 2;
        this.panelTop = (this.height - PANEL_HEIGHT) / 2;

        int buttonWidth = 96;
        int spacing = 10;
        int buttonsLeft = this.panelLeft + (PANEL_WIDTH - (buttonWidth * 2 + spacing)) / 2;
        int buttonsTop = this.panelTop + PANEL_HEIGHT - 32;

        this.addRenderableWidget(Button.builder(Component.translatable("gui.oremine_dimension.yes"), button -> this.answer(true))
                .bounds(buttonsLeft, buttonsTop, buttonWidth, 20)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.oremine_dimension.no"), button -> this.answer(false))
                .bounds(buttonsLeft + buttonWidth + spacing, buttonsTop, buttonWidth, 20)
                .build());
    }

    private void answer(boolean leave) {
        ClientPacketDistributor.sendToServer(new ModPayloads.LeavePlanetPayload(leave));
        this.onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int left = this.panelLeft;
        int top = this.panelTop;
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xE0100E1C);
        graphics.outline(left, top, PANEL_WIDTH, PANEL_HEIGHT, 0xFF4FA8FF);
        graphics.outline(left + 2, top + 2, PANEL_WIDTH - 4, PANEL_HEIGHT - 4, 0x604FA8FF);
        graphics.centeredText(this.font, this.title, this.width / 2, top + 16, 0xFFFFE08A);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
