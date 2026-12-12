package com.subnautica.client.screen;

import com.subnautica.Subnautica;
import com.subnautica.menu.FabricatorMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * The fabricator's screen: the machine's slots, the player's inventory, and a bar that fills while
 * something is being made.
 *
 * <p>
 * The bar is drawn as a filled rectangle rather than a second texture. It is one colour moving
 * in one direction, and a sprite for that is a second file to keep in step with the first.
 */
public class FabricatorScreen extends AbstractContainerScreen<FabricatorMenu>
{
    private static final ResourceLocation BACKGROUND = Subnautica.id("textures/gui/fabricator.png");

    /** The track drawn into the background, in its coordinates. */
    private static final int TRACK_X = 95;
    private static final int TRACK_Y = 35;
    private static final int TRACK_WIDTH = 32;
    private static final int TRACK_HEIGHT = 8;
    private static final int BAR_COLOUR = 0xFF4FC3F7;

    public FabricatorScreen(FabricatorMenu menu, Inventory inventory, Component title)
    {
        super(menu, inventory, title);
    }

    @Override
    protected void init()
    {
        super.init();
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY)
    {
        // The texture is exactly the panel rather than a 256x256 sheet, so its real size is passed.
        // The short form assumes 256 and would sample the left two thirds of the file.
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);

        int filled = Math.round(TRACK_WIDTH * menu.fabricationFraction());
        if (filled > 0)
        {
            graphics.fill(leftPos + TRACK_X, topPos + TRACK_Y, leftPos + TRACK_X + filled, topPos + TRACK_Y + TRACK_HEIGHT, BAR_COLOUR);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
