package com.subnautica.client.screen;

import com.subnautica.Subnautica;
import com.subnautica.equipment.DiveGear;
import com.subnautica.menu.DiveGearMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * The dive gear screen: a tank slot and two chip slots over the diver's own inventory.
 *
 * <p>
 * The slot labels are drawn as text rather than as icons in the background texture. An empty slot
 * in a screen nobody has seen before says nothing about what belongs in it, and three unmarked
 * wells would have a player trying their fins in each one; a word under each is the cheapest
 * version of the answer, and it needs no second asset to keep in step with the menu.
 */
public class DiveGearScreen extends AbstractContainerScreen<DiveGearMenu>
{
    private static final ResourceLocation BACKGROUND = Subnautica.id("textures/gui/dive_gear.png");

    /** Mirrors DiveGearMenu, which mirrors the wells drawn into the texture. */
    private static final int FIRST_SLOT_X = 62;
    private static final int SLOT_PITCH = 18;
    private static final int LABEL_Y = 54;
    private static final int LABEL_COLOUR = 0x404040;

    public DiveGearScreen(DiveGearMenu menu, Inventory inventory, Component title)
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
        // The texture is exactly the panel, not a 256x256 sheet with a panel in the corner, so its
        // real size is passed rather than left to the default. Omitting it samples the left two
        // thirds of the image and stretches them over the whole screen.
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
    {
        super.renderLabels(graphics, mouseX, mouseY);
        label(graphics, DiveGear.TANK, "screen.subnautica.dive_gear.tank");
        label(graphics, DiveGear.CHIP_ONE, "screen.subnautica.dive_gear.chip");
        label(graphics, DiveGear.CHIP_TWO, "screen.subnautica.dive_gear.chip");
    }

    private void label(GuiGraphics graphics, int slot, String key)
    {
        Component text = Component.translatable(key);
        int centre = FIRST_SLOT_X + slot * SLOT_PITCH + 8;
        graphics.drawString(font, text, centre - font.width(text) / 2, LABEL_Y, LABEL_COLOUR, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
