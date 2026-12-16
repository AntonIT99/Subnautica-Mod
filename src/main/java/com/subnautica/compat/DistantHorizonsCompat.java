package com.subnautica.compat;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiFogColorMode;
import com.seibel.distanthorizons.api.interfaces.config.IDhApiConfig;
import com.seibel.distanthorizons.api.interfaces.config.IDhApiConfigValue;
import com.seibel.distanthorizons.api.interfaces.config.client.IDhApiFarFogConfig;
import com.seibel.distanthorizons.api.interfaces.config.client.IDhApiGraphicsConfig;
import com.subnautica.Subnautica;
import com.subnautica.client.render.UnderwaterRendering;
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
 * Every change is an API override, not a write to the player's config: clearing it hands back
 * exactly what they had, and Distant Horizons' menu names us as the mod holding the option.
 */
public final class DistantHorizonsCompat
{
    /** Shown in Distant Horizons' menu beside each option we hold. */
    private static final String DISPLAY_NAME = "Subnautica (underwater)";
    /** Fully opaque: anything Distant Horizons draws is past our fog's far plane. */
    private static final float OPAQUE = 1.0F;
    /** The whole vanilla render distance, measured as Distant Horizons measures it. */
    private static final float WHOLE_RENDER_DISTANCE = 1.0F;

    /** Options we currently hold, so leaving the water clears exactly those and no others. */
    private static final List<IDhApiConfigValue<?>> held = new ArrayList<>();
    private static boolean overriding;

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
        boolean wanted = minecraft.level != null && UnderwaterRendering.isFogActive(minecraft.gameRenderer.getMainCamera());
        if (wanted == overriding)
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

        if (wanted)
        {
            hold(configs.graphics());
        }
        else
        {
            release();
        }
        overriding = wanted;
    }

    private static void hold(IDhApiGraphicsConfig graphics)
    {
        IDhApiFarFogConfig farFog = graphics.fog().farFog();
        set(graphics.fog().enableDhFog(), Boolean.TRUE);
        set(graphics.fog().color(), EDhApiFogColorMode.USE_WORLD_FOG_COLOR);
        set(farFog.farFogMinThickness(), OPAQUE);
        set(farFog.farFogMaxThickness(), OPAQUE);
        set(graphics.overdrawPreventionRadius(), clamp(graphics.overdrawPreventionRadius(), WHOLE_RENDER_DISTANCE));
    }

    private static <T> void set(IDhApiConfigValue<T> option, T value)
    {
        if (option.setValue(value, DISPLAY_NAME))
        {
            held.add(option);
        }
        else
        {
            Subnautica.LOGGER.debug("Distant Horizons refused an API override; its underwater far terrain may show through");
        }
    }

    private static void release()
    {
        for (IDhApiConfigValue<?> option : held)
        {
            option.clearValue();
        }
        held.clear();
    }

    /** Distant Horizons publishes a range for this option; stay inside it rather than be refused. */
    private static float clamp(IDhApiConfigValue<Float> option, float value)
    {
        Float max = option.getMaxValue();
        return max == null ? value : Math.min(value, max);
    }
}
