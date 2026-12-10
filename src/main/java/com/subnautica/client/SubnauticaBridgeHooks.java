package com.subnautica.client;

import com.subnautica.client.render.UnderwaterRendering;
import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModAttachments;
import com.subnautica.survival.AirSource;
import com.subnautica.survival.AirSources;
import com.subnautica.survival.Respiration;
import com.subnautica.survival.SurvivalTuning;
import com.subnautica.world.Depths;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import java.util.Optional;

import dev.testbridge.api.StateBuilder;
import dev.testbridge.api.TestBridge;

/**
 * The only class in this mod that mentions the test bridge, so that a run without the bridge never
 * loads a bridge class. {@link SubnauticaClient} enters it only after checking that the mod is
 * there, and the check uses the literal mod id rather than a constant from the bridge — naming the
 * constant would load the class the check exists to avoid.
 *
 * <p>
 * What it publishes is what the game <em>did</em>, not what it was asked to do: the breath the
 * server last synced, the charge on the tank the player is actually wearing, and the fog values the
 * renderer was handed this frame. A source that recomputed those from the model would only prove
 * the model agrees with itself, and would have been silent about every bug worth finding.
 */
final class SubnauticaBridgeHooks
{
    private SubnauticaBridgeHooks()
    {}

    static void register()
    {
        TestBridge.registerStateSource("subnautica", state ->
        {
            // The numbers every measurement hangs on, published whether or not a player exists. A
            // check that does not know them cannot tell "the rule is broken" from "the rule was
            // configured away": the one crush death this project has on record came from a
            // pressure threshold set by hand in a config that git ignores.
            writeTuning(state);

            LocalPlayer player = Minecraft.getInstance().player;
            state.put("inWorld", player != null);
            if (player == null)
            {
                return;
            }
            writeOxygen(state, player);
            writeWater(state, player);
        });
    }

    private static void writeTuning(StateBuilder state)
    {
        SurvivalTuning tuning = SubnauticaConfig.survivalTuning();
        state.object("tuning", values ->
        {
            values.put("breathTicks", tuning.breathTicks());
            values.put("safeDepth", tuning.safeDepth());
            values.put("depthPenaltyInterval", tuning.depthPenaltyInterval());
            values.put("tankTransferChunk", tuning.tankTransferChunk());
            values.put("pressureSafeDepth", tuning.pressureSafeDepth());
        });
    }

    private static void writeOxygen(StateBuilder state, LocalPlayer player)
    {
        SurvivalTuning tuning = SubnauticaConfig.survivalTuning();
        int capacity = tuning.capacity(Respiration.level(player));
        float breath = player.getData(ModAttachments.OXYGEN.get()).breath(capacity);
        Optional<AirSource> tank = AirSources.active(player);

        state.object("oxygen", oxygen ->
        {
            oxygen.put("customOxygen", FeatureSettings.isEnabled(Feature.CUSTOM_OXYGEN, player.level()));
            oxygen.put("ambientPressure", FeatureSettings.isEnabled(Feature.AMBIENT_PRESSURE, player.level()));
            oxygen.put("breath", breath);
            oxygen.put("capacity", capacity);
            oxygen.put("secondsLeft", breath / 20.0);
            oxygen.put("tankCharge", tank.map(AirSource::charge).orElse(0));
            oxygen.put("tankCapacity", tank.map(AirSource::capacity).orElse(0));
            // Our loop holds vanilla air full so vanilla drowning cannot fire beside ours. If this
            // ever drifts below its maximum while custom oxygen is on, two drowning paths are live.
            oxygen.put("vanillaAir", player.getAirSupply());
            oxygen.put("vanillaMaxAir", player.getMaxAirSupply());
        });
    }

    private static void writeWater(StateBuilder state, LocalPlayer player)
    {
        UnderwaterRendering.AppliedFog fog = UnderwaterRendering.applied();
        state.object("water", water ->
        {
            water.put("seaLevel", Depths.seaLevel(player.level()));
            water.put("eyeDepth", Depths.below(player.level(), player.getEyeY()));
            water.put("fogApplied", fog.applied());
            water.put("fogDepth", fog.depth());
            water.object("fogColour", colour ->
            {
                colour.put("red", fog.red());
                colour.put("green", fog.green());
                colour.put("blue", fog.blue());
            });
            water.put("fogNear", fog.near());
            water.put("fogFar", fog.far());
        });
    }
}
