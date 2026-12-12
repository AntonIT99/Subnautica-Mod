package com.subnautica.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.subnautica.Subnautica;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModEffects;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The swimming light a mesmer puts in your eyes while it has hold of you.
 *
 * <p>
 * Without it the lure is invisible: the pull is gentle enough to be mistaken for a current, and a
 * player dragged towards something by nothing at all has no way to learn the rule that saves them.
 * This is what makes "look away" discoverable - it comes on when the hold takes, and it goes when
 * the hold breaks, so turning your head is answered immediately.
 *
 * <p>
 * Like the oxygen vignette it draws in the GUI pass with no shader program of its own, so Iris, a
 * shader pack, Sodium and plain vanilla all treat it the same. It has a switch in the client
 * config because a slow full-screen pulse is exactly the sort of thing a player may need gone.
 *
 * <p>
 * The art is {@code subnautica_flow}'s, which drew it already half transparent - 29% to 57% across
 * the image - because it was made to be laid over a view. Its other screen is an opaque fractal
 * that leaves nothing visible at all, and is not imported.
 */
public final class HypnosisOverlayLayer implements LayeredDraw.Layer
{
    private static final ResourceLocation TEXTURE = Subnautica.id("textures/gui/hypnosis.png");
    private static final int TEXTURE_WIDTH = 354;
    private static final int TEXTURE_HEIGHT = 250;

    /**
     * Ceiling on the drawn strength, and the weight of each of the two copies.
     *
     * <p>
     * The art is 29% to 57% opaque in itself, so these do not multiply out to anything like a
     * solid screen. They were raised once after looking: a shader pack's bloom had been flattering
     * the overlay, and with plain rendering the first setting was almost invisible.
     */
    private static final float MAX_ALPHA = 0.95F;
    private static final float COPY_WEIGHT = 0.62F;

    /** How deep the breathing goes beneath that ceiling. */
    private static final float PULSE_DEPTH = 0.18F;

    /** Ticks for one breath of the pulse. Slow, because a fast one is a strobe. */
    private static final float PULSE_PERIOD = 46.0F;

    /** Share of the gap closed per tick while fading in or out: about a third of a second. */
    private static final float FADE = 0.12F;

    private float strength;
    private float phase;

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker)
    {
        if (!SubnauticaConfig.HYPNOSIS_OVERLAY.getAsBoolean())
        {
            this.strength = 0.0F;
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui)
        {
            this.strength = 0.0F;
            return;
        }

        // Chased rather than switched, so the hold arriving and breaking both read as the screen
        // clearing or clouding over, not as a frame that changed.
        float target = player.hasEffect(ModEffects.HYPNOSIS) ? 1.0F : 0.0F;
        this.strength = chase(this.strength, target, deltaTracker.getGameTimeDeltaTicks());
        if (this.strength <= 0.01F)
        {
            return;
        }

        // Carried here rather than read off the world clock, so the breath is smooth at any
        // frame rate and does not jump when the player's tick count does.
        this.phase = (this.phase + deltaTracker.getGameTimeDeltaTicks()) % PULSE_PERIOD;
        float breath = Mth.sin(this.phase / PULSE_PERIOD * Mth.TWO_PI);
        float alpha = this.strength * MAX_ALPHA * (1.0F - PULSE_DEPTH * (0.5F - breath * 0.5F));

        int width = graphics.guiWidth();
        int height = graphics.guiHeight();

        RenderSystem.enableBlend();
        graphics.setColor(1.0F, 1.0F, 1.0F, alpha * COPY_WEIGHT);
        graphics.blit(TEXTURE, 0, 0, width, height, 0.0F, 0.0F, TEXTURE_WIDTH, TEXTURE_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);

        // And again mirrored. The donor drew its ring of light left of centre and low, and
        // nothing short of cropping it or magnifying it fivefold brings that ring to the middle;
        // drawn against its own reflection it closes in from both sides instead, which is what
        // being transfixed should feel like and cannot be read as a light leak on one side.
        graphics.pose().pushPose();
        graphics.pose().translate(width, 0.0F, 0.0F);
        graphics.pose().scale(-1.0F, 1.0F, 1.0F);
        graphics.blit(TEXTURE, 0, 0, width, height, 0.0F, 0.0F, TEXTURE_WIDTH, TEXTURE_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        graphics.pose().popPose();

        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private static float chase(float current, float target, float ticks)
    {
        float step = Math.min(1.0F, FADE * Math.max(ticks, 0.0F));
        return current + (target - current) * step;
    }
}
