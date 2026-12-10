package com.subnautica.client.hud;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;

/**
 * The screen closing in as the last air goes. Subnautica's tell that you have seconds, not
 * minutes, and the one piece of feedback that reaches a player who is not watching the HUD.
 *
 * <p>
 * It darkens the edges in the GUI pass, with no shader program and no change to the world
 * render, which is why it behaves the same with Iris and a shader pack loaded, with Sodium alone,
 * and with neither: none of them owns this pass. Turning it off in the client config leaves nothing
 * behind, because there is nothing to leave behind.
 *
 * <p>
 * It reads total air rather than lung air, so breathing from a tank does not look like dying.
 */
public final class OxygenVignetteLayer implements LayeredDraw.Layer
{
    /** Share of a lungful, tank included, at which the darkening starts. */
    private static final float THRESHOLD = 0.3F;
    private static final float MAX_ALPHA = 0.78F;
    /** Band thickness as a share of the shorter screen edge. */
    private static final float BAND = 0.22F;

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker)
    {
        if (!SubnauticaConfig.OXYGEN_VIGNETTE.getAsBoolean())
        {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.gameMode == null || !minecraft.gameMode.canHurtPlayer())
        {
            return;
        }

        OxygenDisplay.read(player, deltaTracker).filter(OxygenDisplay.Reading::customOxygen).ifPresent(reading -> draw(graphics, reading));
    }

    private void draw(GuiGraphics graphics, OxygenDisplay.Reading reading)
    {
        float remaining = reading.totalFraction();
        if (remaining >= THRESHOLD)
        {
            return;
        }

        int alpha = (int) (MAX_ALPHA * 255.0F * (THRESHOLD - remaining) / THRESHOLD);
        if (alpha <= 0)
        {
            return;
        }

        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        int band = Math.max(1, (int) (Math.min(width, height) * BAND));
        int edge = alpha << 24;

        graphics.fillGradient(0, 0, width, band, edge, 0);
        graphics.fillGradient(0, height - band, width, height, 0, edge);
        horizontalGradient(graphics, 0, band, height - band, true, alpha);
        horizontalGradient(graphics, width - band, band, height - band, false, alpha);
    }

    /**
     * Vanilla's gradient fill only runs top to bottom, so the side bands are drawn as one-pixel
     * columns. A few hundred fills in the GUI pass cost nothing next to a frame of terrain.
     */
    private void horizontalGradient(GuiGraphics graphics, int x, int top, int bottom, boolean fadeRight, int alpha)
    {
        int band = Math.max(1, (int) (Math.min(graphics.guiWidth(), graphics.guiHeight()) * BAND));
        for (int column = 0; column < band; column++)
        {
            float strength = fadeRight ? 1.0F - (float) column / band : (float) column / band;
            int columnAlpha = (int) (alpha * strength);
            if (columnAlpha > 0)
            {
                graphics.fill(x + column, top, x + column + 1, bottom, columnAlpha << 24);
            }
        }
    }
}
