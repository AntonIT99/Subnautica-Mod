package com.subnautica.client.render;

import com.subnautica.config.FeatureSettings;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.render.WaterProfile;
import com.subnautica.world.Depths;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ViewportEvent;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;

import java.util.OptionalDouble;

/**
 * What the player sees underwater: the colour of the water, how far they can see through it, and a
 * camera that is never quite still.
 *
 * <p>
 * All of it goes through NeoForge's viewport events. There is no mixin here, and that is the
 * point of P2: Sodium replaces chunk rendering, Iris replaces the whole pipeline and Distant
 * Horizons draws terrain we do not control, so a hook into any of those shared paths would break
 * two of the three. These events are the sanctioned seam, and they work the same whichever of the
 * three is installed.
 *
 * <p>
 * A shader pack can still override what we ask for, because a pack owns its own water. That is
 * expected rather than a failure, and {@link com.subnautica.compat.IrisCompat} is where a
 * pack-specific policy will go if the visual pass finds one is needed.
 *
 * <p>
 * The four client switches map onto distinct things, so each is worth having on its own:
 * <ul>
 * <li><b>water</b> — the colour of the water. Off, and Minecraft's own water colour stands.
 * <li><b>lighting</b> — whether that colour darkens with depth. Off, and the surface colour is used
 * at every depth, which is the right answer for anyone who finds the deep too dark to play in.
 * <li><b>fog</b> — how far the eye reaches. Off, and vanilla's water fog distance stands.
 * <li><b>camera</b> — the slow roll underwater.
 * </ul>
 */
public final class UnderwaterRendering
{
    /**
     * Degrees of roll at the extreme of the sway, and how many ticks one full cycle takes. Small
     * and slow on purpose: enough to tell the eye it is floating, not enough to fight the aim of a
     * player lining up a shot, and nowhere near enough to make anyone ill.
     */
    private static final float SWAY_DEGREES = 0.55F;
    private static final float SWAY_PERIOD_TICKS = 110.0F;

    /**
     * What the fog events last handed to the renderer. Kept so a test run can assert the numbers
     * the frame was actually drawn with, instead of recomputing them and proving only that the
     * model agrees with itself. A screenshot says the water looks wrong; this says by how much.
     */
    public record AppliedFog(boolean applied, double depth, float red, float green, float blue, float near, float far)
    {
        public static final AppliedFog NONE = new AppliedFog(false, 0.0, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
    }

    private static volatile AppliedFog applied = AppliedFog.NONE;

    private UnderwaterRendering()
    {}

    /** The last fog the renderer was given, or {@link AppliedFog#NONE} above water. */
    public static AppliedFog applied()
    {
        return applied;
    }

    public static void register(IEventBus gameEventBus)
    {
        gameEventBus.addListener(ViewportEvent.ComputeFogColor.class, UnderwaterRendering::onFogColour);
        gameEventBus.addListener(ViewportEvent.RenderFog.class, UnderwaterRendering::onFogDistance);
        gameEventBus.addListener(ViewportEvent.ComputeCameraAngles.class, UnderwaterRendering::onCameraAngles);
    }

    private static void onFogColour(final ViewportEvent.ComputeFogColor event)
    {
        if (!SubnauticaConfig.WATER.getAsBoolean())
        {
            return;
        }

        OptionalDouble depth = underwaterDepth(event.getCamera());
        if (depth.isEmpty())
        {
            applied = AppliedFog.NONE;
            return;
        }

        double lit = SubnauticaConfig.LIGHTING.getAsBoolean() ? depth.getAsDouble() : 0.0;
        WaterProfile profile = WaterProfile.DEFAULT;
        event.setRed(profile.redAt(lit));
        event.setGreen(profile.greenAt(lit));
        event.setBlue(profile.blueAt(lit));

        AppliedFog previous = applied;
        applied = new AppliedFog(true, depth.getAsDouble(), event.getRed(), event.getGreen(), event.getBlue(), previous.near(), previous.far());
    }

    private static void onFogDistance(final ViewportEvent.RenderFog event)
    {
        // Terrain fog only. Sky fog feeds the horizon blend, and taking that over as well makes the
        // surface transition flicker when the camera crosses the waterline.
        if (!SubnauticaConfig.FOG.getAsBoolean() || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN)
        {
            return;
        }

        underwaterDepth(event.getCamera()).ifPresent(depth ->
        {
            WaterProfile profile = WaterProfile.DEFAULT;
            event.setNearPlaneDistance(profile.nearDistance());
            event.setFarPlaneDistance(profile.visibilityAt(depth));
            // The event only takes effect when it is cancelled: cancelling here means "use these
            // distances", not "draw no fog".
            event.setCanceled(true);

            AppliedFog previous = applied;
            applied = new AppliedFog(true, depth, previous.red(), previous.green(), previous.blue(), event.getNearPlaneDistance(), event.getFarPlaneDistance());
        });
    }

    private static void onCameraAngles(final ViewportEvent.ComputeCameraAngles event)
    {
        if (!SubnauticaConfig.CAMERA.getAsBoolean())
        {
            return;
        }

        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || underwaterDepth(event.getCamera()).isEmpty())
        {
            return;
        }

        double time = level.getGameTime() + event.getPartialTick();
        float sway = (float) Math.sin(time / SWAY_PERIOD_TICKS * 2.0 * Math.PI) * SWAY_DEGREES;
        event.setRoll(event.getRoll() + sway);
    }

    /**
     * The camera's depth when our water rendering applies, empty otherwise.
     *
     * <p>
     * Empty covers three cases that all mean "leave this alone": the camera is not in water, the
     * dimension is not ours and the player has not asked for our look outside our dimensions, or
     * there is no level yet.
     */
    private static OptionalDouble underwaterDepth(Camera camera)
    {
        if (camera.getFluidInCamera() != FogType.WATER)
        {
            return OptionalDouble.empty();
        }

        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !appliesIn(level))
        {
            return OptionalDouble.empty();
        }

        return OptionalDouble.of(Depths.below(level, camera.getPosition().y));
    }

    private static boolean appliesIn(ClientLevel level)
    {
        return FeatureSettings.isModDimension(level.dimension()) || SubnauticaConfig.APPLY_OUTSIDE_MOD_DIMENSIONS.getAsBoolean();
    }
}
