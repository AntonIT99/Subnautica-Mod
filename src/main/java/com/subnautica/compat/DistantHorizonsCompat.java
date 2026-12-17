package com.subnautica.compat;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiFogColorMode;
import com.seibel.distanthorizons.api.interfaces.config.IDhApiConfig;
import com.seibel.distanthorizons.api.interfaces.config.IDhApiConfigValue;
import com.seibel.distanthorizons.api.interfaces.config.client.IDhApiFarFogConfig;
import com.seibel.distanthorizons.api.interfaces.config.client.IDhApiGraphicsConfig;
import com.subnautica.Subnautica;
import com.subnautica.client.render.UnderwaterRendering;
import com.subnautica.world.CraterDimension;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

/**
 * The only class that touches Distant Horizons. Enter it after {@link OptionalMods#isLoaded} has
 * said Distant Horizons is there, never before, for the reason {@link IrisCompat} gives.
 *
 * <p>
 * What this is for: below the surface of our ocean, Distant Horizons' far terrain does not agree
 * with the real chunks. Its water is invisible from beneath, so sky shows past the loaded chunks
 * with the distant sea floor standing in it, and LOD geometry drawn behind real blocks stripes
 * the near sea floor. Neither can be fixed from outside, and the cause is not ours: the LOD data
 * holds the water, and Distant Horizons reads our real sea level. What a mod can do is make the
 * far terrain agree with what our fog already says, which is that nothing is visible that far
 * down. So while our underwater fog is drawing, this pulls Distant Horizons' far fog fully opaque
 * in the world fog colour, which {@link UnderwaterRendering} has already set to the water's, and
 * clips LODs out of the vanilla render distance so they cannot stripe real terrain.
 *
 * <p>
 * The second thing it does holds for the whole Crater, above the water as well as under it. Distant
 * Horizons leaves out what lies below a set height and gets no light from the sky, which it takes
 * for a cave. Under the sea that is the water beneath anything at all: the Floating Island came out
 * as a pillar of rock down to the seabed, every Tree Mushroom as a solid drum, and an arch filled
 * in. So its cave culling is off while the camera is in the Crater.
 *
 * <p>
 * Every change is an API override, not a write to the player's config: clearing it hands back
 * exactly what they had, and Distant Horizons' menu names us as the mod holding the option.
 */
public final class DistantHorizonsCompat
{
    /** Shown in Distant Horizons' menu beside each option we hold. */
    private static final String DISPLAY_NAME = "Subnautica (underwater)";
    private static final String CRATER_DISPLAY_NAME = "Subnautica (the Crater)";
    /** Fully opaque: anything Distant Horizons draws is past our fog's far plane. */
    private static final float OPAQUE = 1.0F;
    /** The whole vanilla render distance, measured as Distant Horizons measures it. */
    private static final float WHOLE_RENDER_DISTANCE = 1.0F;

    /** Options we currently hold, so leaving the water clears exactly those and no others. */
    private static final List<IDhApiConfigValue<?>> held = new ArrayList<>();
    private static boolean overriding;
    /** The same for the Crater, kept apart because the two come and go on their own. */
    private static final List<IDhApiConfigValue<?>> heldInCrater = new ArrayList<>();
    private static boolean inCrater;

    private DistantHorizonsCompat()
    {}

    public static void register(IEventBus gameEventBus)
    {
        gameEventBus.addListener(ClientTickEvent.Post.class, event -> update());
    }

    /**
     * Once a tick rather than per frame: the switch happens when the camera crosses the waterline
     * or the dimension changes, and a tick of lag at that moment is lost in the transition.
     */
    private static void update()
    {
        Minecraft minecraft = Minecraft.getInstance();
        boolean underwater = minecraft.level != null && UnderwaterRendering.isFogActive(minecraft.gameRenderer.getMainCamera());
        boolean crater = minecraft.level != null && minecraft.level.dimension() == CraterDimension.CRATER;
        if (underwater == overriding && crater == inCrater)
        {
            return;
        }

        // Null until Distant Horizons has finished its own start-up; asking again next tick is
        // simpler than binding its init event for a state that lasts a few seconds.
        IDhApiConfig configs = DhApi.Delayed.configs;
        if (configs == null)
        {
            return;
        }

        if (underwater != overriding)
        {
            if (underwater)
            {
                hold(configs.graphics());
            }
            else
            {
                release(held);
            }
            overriding = underwater;
        }
        if (crater != inCrater)
        {
            if (crater)
            {
                set(configs.graphics().caveCullingEnabled(), Boolean.FALSE, CRATER_DISPLAY_NAME, heldInCrater);
            }
            else
            {
                release(heldInCrater);
            }
            inCrater = crater;
        }
    }

    private static void hold(IDhApiGraphicsConfig graphics)
    {
        IDhApiFarFogConfig farFog = graphics.fog().farFog();
        set(graphics.fog().enableDhFog(), Boolean.TRUE, DISPLAY_NAME, held);
        set(graphics.fog().color(), EDhApiFogColorMode.USE_WORLD_FOG_COLOR, DISPLAY_NAME, held);
        set(farFog.farFogMinThickness(), OPAQUE, DISPLAY_NAME, held);
        set(farFog.farFogMaxThickness(), OPAQUE, DISPLAY_NAME, held);
        set(graphics.overdrawPreventionRadius(), clamp(graphics.overdrawPreventionRadius(), WHOLE_RENDER_DISTANCE), DISPLAY_NAME, held);
    }

    private static <T> void set(IDhApiConfigValue<T> option, T value, String holder, List<IDhApiConfigValue<?>> into)
    {
        if (option.setValue(value, holder))
        {
            into.add(option);
        }
        else
        {
            Subnautica.LOGGER.debug("Distant Horizons refused an API override; its far terrain may not match the near");
        }
    }

    private static void release(List<IDhApiConfigValue<?>> options)
    {
        for (IDhApiConfigValue<?> option : options)
        {
            option.clearValue();
        }
        options.clear();
    }

    /** Distant Horizons publishes a range for this option; stay inside it rather than be refused. */
    private static float clamp(IDhApiConfigValue<Float> option, float value)
    {
        Float max = option.getMaxValue();
        return max == null ? value : Math.min(value, max);
    }
}
