package com.subnautica.client.hud;

import com.subnautica.config.SubnauticaConfig;
import com.subnautica.equipment.Heading;
import com.subnautica.item.ChipItem;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The compass tape, drawn while a diver has a chip installed that asks for one.
 *
 * <p>
 * A strip of headings sliding past a centre mark, which is the shape a compass takes in a diving
 * HUD: a dial would have to be read, and a tape is read by not reading it. Only the arc the diver
 * is facing is drawn, so the thing in the middle is always where they are going.
 *
 * <p>
 * Built from filled rectangles and the font, like the oxygen bar beside it and for the same
 * reasons: it stays in step with no asset, it cannot end up half-themed, and it draws in the GUI
 * pass, so a shader pack and Distant Horizons never see it at all.
 *
 * <p>
 * It is on screen only when a chip is installed, which is the whole of the chip's point: nothing
 * else in the mod is bought with a slot rather than with a recipe.
 */
public final class CompassHudLayer implements LayeredDraw.Layer
{
    /** Degrees either side of the heading that fit on the tape. */
    private static final float ARC = 45.0F;
    private static final int WIDTH = 150;
    private static final int HEIGHT = 13;
    private static final int TOP = 6;

    /** Degrees between ticks. Which of them carry letters is {@link Heading}'s to say. */
    private static final int TICK_DEGREES = 15;

    private static final int BACKDROP = 0x80000000;
    private static final int TICK_COLOUR = 0x80E3F6FF;
    private static final int POINT_COLOUR = 0xFFE3F6FF;
    private static final int CENTRE_COLOUR = 0xFF4FC3F7;

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker)
    {
        if (!SubnauticaConfig.HUD.getAsBoolean())
        {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || !ChipItem.installed(player, ChipItem::showsHeading))
        {
            return;
        }
        draw(graphics, minecraft, Heading.fromYaw(player.getViewYRot(deltaTracker.getGameTimeDeltaPartialTick(false))));
    }

    private void draw(GuiGraphics graphics, Minecraft minecraft, float heading)
    {
        int centre = graphics.guiWidth() / 2;
        int left = centre - WIDTH / 2;
        float pixelsPerDegree = WIDTH / (ARC * 2.0F);

        graphics.fill(left - 1, TOP - 1, left + WIDTH + 1, TOP + HEIGHT + 1, BACKDROP);

        // Walk the ticks around the diver rather than the whole circle: at most one arc's worth is
        // ever on screen, and starting from a rounded heading keeps the marks still as they pass.
        int first = Mth.floor((heading - ARC) / TICK_DEGREES) * TICK_DEGREES;
        for (int degrees = first; degrees <= heading + ARC; degrees += TICK_DEGREES)
        {
            float offset = Mth.wrapDegrees(degrees - heading);
            int x = centre + Math.round(offset * pixelsPerDegree);
            if (Heading.isPoint(degrees))
            {
                String point = Heading.pointAt(degrees);
                graphics.drawString(minecraft.font, point, x - minecraft.font.width(point) / 2, TOP + 3, POINT_COLOUR, true);
            }
            else
            {
                graphics.fill(x, TOP + 1, x + 1, TOP + 4, TICK_COLOUR);
            }
        }

        // The mark the tape is read against, and the number for anyone who wants it exact.
        graphics.fill(centre, TOP - 1, centre + 1, TOP + HEIGHT + 1, CENTRE_COLOUR);
        Component degrees = Component.translatable("hud.subnautica.heading", Mth.floor(heading));
        graphics.drawString(minecraft.font, degrees, centre - minecraft.font.width(degrees) / 2, TOP + HEIGHT + 3, POINT_COLOUR, true);
    }
}
