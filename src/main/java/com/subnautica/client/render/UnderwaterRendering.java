package com.subnautica.client.render;

import com.subnautica.config.FeatureSettings;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.item.FlashlightItem;
import com.subnautica.render.WaterProfile;
import com.subnautica.world.Depths;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ViewportEvent;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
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
     * What a lit flashlight is worth: how much further the eye reaches, and how much of the way to
     * white the water is lifted.
     *
     * <p>
     * This is the mod's portable light, and it is a change to the viewport rather than a light in
     * the world - {@link FlashlightItem} says why. Keeping it here keeps it on the same events as
     * the rest of P2, so it behaves identically under Iris, under Sodium alone and under neither,
     * and a shader pack that owns its own water overrides it the same way it overrides the rest.
     */
    private static final float TORCH_REACH = 2.1F;
    private static final float TORCH_LIFT = 0.22F;

    /**
     * How long the water takes to finish changing colour when a diver crosses a biome border, as
     * the time constant of an exponential approach rather than a hard cut. The Crater has 44
     * biomes and the shelf has borders every few hundred blocks, so the cut is the thing that
     * would be noticed. Vanilla blends its own water fog over five seconds, linearly; this is
     * faster because our hues differ more from each other than vanilla's do.
     */
    private static final float COLOUR_BLEND_SECONDS = 1.5F;

    /**
     * What the fog events last handed to the renderer. Kept so a test run can assert the numbers
     * the frame was actually drawn with, instead of recomputing them and proving only that the
     * model agrees with itself. A screenshot says the water looks wrong; this says by how much.
     */
    public record AppliedFog(boolean colour, boolean distance, double depth, float red, float green, float blue, float near, float far, int biomeColour)
    {
        public static final AppliedFog NONE = new AppliedFog(false, false, 0.0, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0);

        /** True when either half of our fog reached the renderer on the last frame that drew one. */
        public boolean applied()
        {
            return colour || distance;
        }

        /** The same frame with our colour withdrawn, for the frame after the water switch goes off. */
        AppliedFog withoutColour()
        {
            return new AppliedFog(false, distance, depth, 0.0F, 0.0F, 0.0F, near, far, 0);
        }

        /** The same frame with our view distance withdrawn, for the frame after the fog switch goes off. */
        AppliedFog withoutDistance()
        {
            return new AppliedFog(colour, false, depth, red, green, blue, 0.0F, 0.0F, biomeColour);
        }
    }

    private static volatile AppliedFog applied = AppliedFog.NONE;

    /**
     * The roll the camera event last added, in degrees, for the same reason {@link AppliedFog} is
     * kept. A sway of half a degree does not read in a still frame, so a check with no number to
     * look at could only assert that the switch does not crash.
     */
    private static volatile float appliedRoll;

    /** The hue being drawn, partway between the biome left behind and the one being entered. */
    private static int blendedColour;
    /** When that was last moved, as a nanosecond clock; zero means "no water behind us". */
    private static long blendedAt;

    private UnderwaterRendering()
    {}

    /** The last fog the renderer was given, or {@link AppliedFog#NONE} above water. */
    public static AppliedFog applied()
    {
        return applied;
    }

    /** The roll our camera event last added, in degrees, or zero when it did not apply. */
    public static float appliedRoll()
    {
        return appliedRoll;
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
            // Withdrawn rather than left as it was: a switch a check cannot see turn off is a
            // switch a check cannot prove works, and P2 is asked to prove exactly that.
            applied = applied.withoutColour();
            return;
        }

        OptionalDouble depth = underwaterDepth(event.getCamera());
        if (depth.isEmpty())
        {
            applied = AppliedFog.NONE;
            blendedAt = 0L;
            return;
        }

        double lit = SubnauticaConfig.LIGHTING.getAsBoolean() ? depth.getAsDouble() : 0.0;
        int biomeColour = waterColour(event.getCamera());
        WaterProfile profile = WaterProfile.DEFAULT.withSurfaceColour(biomeColour);
        float lift = torchLit() ? TORCH_LIFT : 0.0F;
        event.setRed(Mth.lerp(lift, profile.redAt(lit), 1.0F));
        event.setGreen(Mth.lerp(lift, profile.greenAt(lit), 1.0F));
        event.setBlue(Mth.lerp(lift, profile.blueAt(lit), 1.0F));

        AppliedFog previous = applied;
        applied = new AppliedFog(true, previous.distance(), depth.getAsDouble(), event.getRed(), event.getGreen(), event.getBlue(), previous.near(), previous.far(), biomeColour);
    }

    private static void onFogDistance(final ViewportEvent.RenderFog event)
    {
        if (!SubnauticaConfig.FOG.getAsBoolean())
        {
            applied = applied.withoutDistance();
            return;
        }

        // Terrain fog only. Sky fog feeds the horizon blend, and taking that over as well makes the
        // surface transition flicker when the camera crosses the waterline. This mode is not our
        // switch being off, so it withdraws nothing: the same frame fires this event several times.
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN)
        {
            return;
        }

        underwaterDepth(event.getCamera()).ifPresent(depth ->
        {
            WaterProfile profile = WaterProfile.DEFAULT;
            event.setNearPlaneDistance(profile.nearDistance());
            event.setFarPlaneDistance(profile.visibilityAt(depth) * (torchLit() ? TORCH_REACH : 1.0F));
            // The event only takes effect when it is cancelled: cancelling here means "use these
            // distances", not "draw no fog".
            event.setCanceled(true);

            AppliedFog previous = applied;
            applied = new AppliedFog(previous.colour(), true, depth, previous.red(), previous.green(), previous.blue(), event.getNearPlaneDistance(), event.getFarPlaneDistance(),
                previous.biomeColour());
        });
    }

    private static void onCameraAngles(final ViewportEvent.ComputeCameraAngles event)
    {
        if (!SubnauticaConfig.CAMERA.getAsBoolean())
        {
            appliedRoll = 0.0F;
            return;
        }

        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || underwaterDepth(event.getCamera()).isEmpty())
        {
            appliedRoll = 0.0F;
            return;
        }

        double time = level.getGameTime() + event.getPartialTick();
        float sway = (float) Math.sin(time / SWAY_PERIOD_TICKS * 2.0 * Math.PI) * SWAY_DEGREES;
        event.setRoll(event.getRoll() + sway);
        appliedRoll = sway;
    }

    /**
     * Whether the player this client is drawing for is holding a lit flashlight.
     *
     * <p>
     * Read off the held stack's component, which the server already syncs, so there is no packet
     * and no state of our own to keep in step. It lights what this player sees and nothing else:
     * another diver's torch does not open this diver's water, which is the honest consequence of
     * doing it in the viewport.
     */
    private static boolean torchLit()
    {
        return Minecraft.getInstance().player != null && FlashlightItem.inHandOf(Minecraft.getInstance().player);
    }

    /**
     * The biome's own water colour at the camera, eased towards as the diver crosses a border.
     *
     * <p>
     * Read from the biome rather than from what the fog event arrives carrying, which was the
     * first attempt and is wrong in a way that is easy to miss: the colour on the event is the
     * biome's hue <em>normalised to full brightness</em> - every biome arrives with its brightest
     * channel at 255, so the Blood Kelp Zone's near-black {@code #0E1424} reads as {@code #638EFF}
     * and the Grand Reef's {@code #0B2E3C} as {@code #2FC4FF}. Building on that would throw away
     * exactly the part P7 authored, the difference between a bright shallow and a dark deep, and
     * leave every biome starting from the same brightness.
     */
    private static int waterColour(Camera camera)
    {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null)
        {
            return WaterProfile.DEFAULT.surfaceColour();
        }

        int target = level.getBiome(BlockPos.containing(camera.getPosition())).value().getWaterFogColor();
        long now = System.nanoTime();
        long previous = blendedAt;
        blendedAt = now;
        if (previous == 0L)
        {
            blendedColour = target;
            return target;
        }

        // Frame-rate independent on purpose: a per-frame fraction would blend four times as fast
        // at 240 fps as at 60, and this is a duration a player feels rather than a number.
        float elapsed = Math.min((now - previous) / 1.0E9F, 1.0F);
        blendedColour = blend(blendedColour, target, 1.0F - (float) Math.exp(-elapsed / COLOUR_BLEND_SECONDS));
        return blendedColour;
    }

    private static int blend(int from, int to, float fraction)
    {
        int blended = 0;
        for (int shift = 16; shift >= 0; shift -= 8)
        {
            blended |= Mth.clamp(Math.round(Mth.lerp(fraction, from >> shift & 0xFF, to >> shift & 0xFF)), 0, 255) << shift;
        }
        return blended;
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

    /**
     * Whether our underwater fog is drawing this frame. Distant Horizons draws its far terrain in a
     * pass of its own, so its integration needs the same answer our fog events act on, or the two
     * fogs would disagree about where the water starts.
     */
    public static boolean isFogActive(Camera camera)
    {
        return SubnauticaConfig.FOG.getAsBoolean() && underwaterDepth(camera).isPresent();
    }

    private static boolean appliesIn(ClientLevel level)
    {
        return FeatureSettings.isModDimension(level.dimension()) || SubnauticaConfig.APPLY_OUTSIDE_MOD_DIMENSIONS.getAsBoolean();
    }
}
