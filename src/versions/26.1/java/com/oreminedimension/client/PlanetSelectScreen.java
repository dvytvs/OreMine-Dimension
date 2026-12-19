package com.oreminedimension.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import com.oreminedimension.ModPayloads;
import com.oreminedimension.OreMineDimension;

/**
 * GUI opened by the red (unbound) Beacon Vector: lets the player pick Mars or Moon.
 */
public class PlanetSelectScreen extends Screen {
    private static final Identifier MARS_ICON =
            Identifier.fromNamespaceAndPath(OreMineDimension.MODID, "textures/gui/mars_icon.png");
    private static final Identifier MOON_ICON =
            Identifier.fromNamespaceAndPath(OreMineDimension.MODID, "textures/gui/moon_icon.png");

    private static final int PANEL_WIDTH = 216;
    private static final int PANEL_HEIGHT = 128;

    private int panelLeft;
    private int panelTop;

    public PlanetSelectScreen() {
        super(Component.translatable("gui.oremine_dimension.select_planet"));
    }

    @Override
    protected void init() {
        this.panelLeft = (this.width - PANEL_WIDTH) / 2;
        this.panelTop = (this.height - PANEL_HEIGHT) / 2;

        int buttonWidth = 92;
        int buttonHeight = 80;
        int spacing = 12;
        int buttonsLeft = this.panelLeft + (PANEL_WIDTH - (buttonWidth * 2 + spacing)) / 2;
        int buttonsTop = this.panelTop + 34;

        this.addRenderableWidget(new PlanetButton(buttonsLeft, buttonsTop, buttonWidth, buttonHeight,
                Component.translatable("gui.oremine_dimension.planet.mars"), MARS_ICON,
                button -> this.selectPlanet("mars")));
        this.addRenderableWidget(new PlanetButton(buttonsLeft + buttonWidth + spacing, buttonsTop, buttonWidth, buttonHeight,
                Component.translatable("gui.oremine_dimension.planet.moon"), MOON_ICON,
                button -> this.selectPlanet("moon")));
    }

    private void selectPlanet(String planetId) {
        ClientPacketDistributor.sendToServer(new ModPayloads.PlanetSelectPayload(planetId));
        this.onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int left = this.panelLeft;
        int top = this.panelTop;
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xE0100E1C);
        graphics.outline(left, top, PANEL_WIDTH, PANEL_HEIGHT, 0xFF7A5CFF);
        graphics.outline(left + 2, top + 2, PANEL_WIDTH - 4, PANEL_HEIGHT - 4, 0x60FFB060);
        graphics.centeredText(this.font, this.title, this.width / 2, top + 12, 0xFFFFE08A);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
