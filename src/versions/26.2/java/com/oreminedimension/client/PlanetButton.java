package com.oreminedimension.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * A vanilla looking button with a planet icon drawn inside of it.
 * Uses only the standard NeoForge GUI renderer (no OpenGL calls), so it works on OpenGL and Vulkan alike.
 */
public class PlanetButton extends Button {
    private final Identifier icon;

    public PlanetButton(int x, int y, int width, int height, Component message, Identifier icon, OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.icon = icon;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.extractDefaultSprite(graphics);

        int iconSize = Math.min(this.getWidth() - 16, this.getHeight() - 26);
        int iconX = this.getX() + (this.getWidth() - iconSize) / 2;
        int iconY = this.getY() + 6;
        graphics.blit(this.icon, iconX, iconY, iconX + iconSize, iconY + iconSize, 0.0F, 1.0F, 0.0F, 1.0F);

        int textColor = this.isHovered() ? 0xFFFFFFA0 : 0xFFFFFFFF;
        graphics.centeredText(Minecraft.getInstance().font, this.getMessage(),
                this.getX() + this.getWidth() / 2, this.getY() + this.getHeight() - 14, textColor);
    }
}
