package com.subnautica.client.hud;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/**
 * The oxygen readout: remaining breath, the worn tank's charge below it, and the seconds left.
 *
 * <p>
 * Drawn with filled rectangles rather than a texture. That is not a placeholder for art: the
 * HUD atlas this project will eventually use belongs to the P6 PDA work, and until then a bar
 * built from primitives is readable, has no asset to keep in step with the mechanics, and cannot
 * end up half-themed. It sits on the right, above the air-bubble row it replaces.
 */
public final class OxygenHudLayer implements LayeredDraw.Layer
{
    private static final int BAR_WIDTH = 81;
    private static final int BREATH_HEIGHT = 5;
    private static final int TANK_HEIGHT = 3;

    private static final int BACKDROP = 0x90000000;
    private static final int BREATH_COLOUR = 0xFF4FC3F7;
    private static final int BREATH_LOW_COLOUR = 0xFFFF5252;
    private static final int TANK_COLOUR = 0xFF1E88E5;
    private static final int LABEL_COLOUR = 0xFFE3F6FF;

    /** Below this share of a lungful, counting the tank, the bar turns to the warning colour. */
    private static final float LOW_AIR = 0.25F;

    private final Consumer<OxygenDisplay.Reading> observeFrame;

    public OxygenHudLayer(Consumer<OxygenDisplay.Reading> observeFrame)
    {
        this.observeFrame = observeFrame;
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker)
    {
        if (!SubnauticaConfig.HUD.getAsBoolean())
        {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.gameMode == null || !minecraft.gameMode.canHurtPlayer())
        {
            return;
        }

        OxygenDisplay.read(player, deltaTracker).ifPresent(reading ->
        {
            draw(graphics, minecraft, reading);
            observeFrame.accept(reading);
        });
    }

    private void draw(GuiGraphics graphics, Minecraft minecraft, OxygenDisplay.Reading reading)
    {
        int right = graphics.guiWidth() / 2 + 91;
        int left = right - BAR_WIDTH;
        int breathTop = graphics.guiHeight() - 53;
        int tankTop = breathTop - TANK_HEIGHT - 2;

        if (reading.customOxygen())
        {
            int colour = reading.totalFraction() < LOW_AIR ? BREATH_LOW_COLOUR : BREATH_COLOUR;
            bar(graphics, left, breathTop, BAR_WIDTH, BREATH_HEIGHT, reading.breathFraction(), colour);

            Component label = Component.translatable("hud.subnautica.oxygen_seconds", reading.secondsLeft());
            int labelWidth = minecraft.font.width(label);
            graphics.drawString(minecraft.font, label, left - labelWidth - 4, breathTop - 1, LABEL_COLOUR, true);
        }

        // In vanilla mode this is the whole HUD: the air meter stays Minecraft's, and the tank is
        // the only thing the player gained.
        if (reading.hasSource())
        {
            int top = reading.customOxygen() ? tankTop : breathTop;
            bar(graphics, left, top, BAR_WIDTH, TANK_HEIGHT, reading.sourceFraction(), TANK_COLOUR);
        }
    }

    private void bar(GuiGraphics graphics, int x, int y, int width, int height, float fraction, int colour)
    {
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, BACKDROP);
        int filled = Math.round(width * Math.clamp(fraction, 0.0F, 1.0F));
        if (filled > 0)
        {
            graphics.fill(x, y, x + filled, y + height, colour);
        }
    }
}
