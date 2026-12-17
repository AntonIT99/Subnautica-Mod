package com.subnautica.client;

import com.subnautica.client.hud.OxygenDisplay;
import com.subnautica.client.hud.OxygenHudLayer;
import com.subnautica.client.render.UnderwaterRendering;
import com.subnautica.client.screen.DatabankScreen;
import com.subnautica.compat.IrisCompat;
import com.subnautica.compat.OptionalMods;
import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.entity.Fauna;
import com.subnautica.equipment.DiveGear;
import com.subnautica.item.OxygenTankItem;
import com.subnautica.pda.Knowledge;
import com.subnautica.pda.ScanEntries;
import com.subnautica.pda.ScanEntry;
import com.subnautica.pda.ScanProgress;
import com.subnautica.pda.VoiceLines;
import com.subnautica.registry.ModAttachments;
import com.subnautica.registry.ModItems;
import com.subnautica.survival.AirSource;
import com.subnautica.survival.AirSources;
import com.subnautica.survival.OxygenState;
import com.subnautica.survival.Respiration;
import com.subnautica.survival.SurvivalTuning;
import com.subnautica.world.Depths;
import net.neoforged.neoforge.common.ModConfigSpec;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.PrimaryLevelData;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.ref.WeakReference;
import java.net.InetAddress;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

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
    private static final String SCREEN = "screen";
    private static final String BREATH = "breath";
    /**
     * How far under the player to look for a seabed before reporting none: the whole of this
     * ocean, because a seabed here can be eight hundred blocks under a floating player and a
     * shorter scan answers "none" for exactly the deep columns a check cares about. The column is
     * one the client already holds, so the scan costs nothing worth saving.
     */
    private static final int FLOOR_SEARCH = 1024;
    private static final String ERROR = "error";
    private static final String ENABLED = "enabled";
    private static final String WATER = "water";
    private static final String HUD_FIXTURE = "subnautica-p1-hud-fixture";
    private static OxygenDisplay.Reading hudFrame;
    private static WeakReference<LocalPlayer> hudFramePlayer = new WeakReference<>(null);
    private static int hudFrameTick;

    private SubnauticaBridgeHooks()
    {}

    static OxygenHudLayer observedOxygenLayer()
    {
        return new OxygenHudLayer(reading ->
        {
            hudFrame = reading;
            LocalPlayer player = Minecraft.getInstance().player;
            if (hudFramePlayer.get() != player)
            {
                hudFramePlayer = new WeakReference<>(player);
            }
            hudFrameTick = player.tickCount;
        });
    }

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
            if (hudFramePlayer.get() == player && player.tickCount - hudFrameTick < 4)
            {
                state.object("oxygenHud", hud ->
                {
                    hud.put(BREATH, hudFrame.breath());
                    hud.put("capacity", hudFrame.capacity());
                    hud.put("tankCharge", hudFrame.sourceCharge());
                    hud.put("tankCapacity", hudFrame.sourceCapacity());
                    hud.put("seconds", hudFrame.secondsLeft());
                });
            }
            writeWater(state, player);
            writeDatabank(state, player);
            writeVoice(state, player);
            writeWhere(state, player);
        });

        registerActions();
        registerHudFixtureActions();
    }

    private static void registerHudFixtureActions()
    {
        TestBridge.registerAction("hud_fixture_listen", (request, result) ->
        {
            MinecraftServer server = hudFixtureServer();
            int port = request.integer("port", 25576);
            server.submit(() ->
            {
                // Two local development identities need TCP but do not have signing keys.
                server.setUsesAuthentication(false);
                try
                {
                    server.getConnection().startTcpServerListener(InetAddress.getByName("127.0.0.1"), port);
                }
                catch (IOException failure)
                {
                    throw new UncheckedIOException(failure);
                }
            }).join();
            result.put("port", port);
        });

        TestBridge.registerAction("hud_fixture_join", (request, result) ->
        {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null)
            {
                throw new IllegalArgumentException("The guest must be at the title screen");
            }
            String address = "127.0.0.1:" + request.integer("port", 25576);
            ConnectScreen.startConnecting(new TitleScreen(), minecraft, ServerAddress.parseString(address), new ServerData("HUD check", address, ServerData.Type.OTHER), false, null);
            result.put("connecting", true);
        });

        TestBridge.registerAction("hud_fixture_seed", (request, result) ->
        {
            MinecraftServer server = hudFixtureServer();
            String name = request.require("player");
            server.submit(() ->
            {
                ServerPlayer player = hudFixturePlayer(server, name);
                player.setData(ModAttachments.OXYGEN.get(), new OxygenState(request.integer(BREATH, 900)));
                int charge = request.integer("charge", -1);
                if (charge >= 0)
                {
                    setFixtureTank(player, charge, request.flag("gear", true));
                }
            }).join();
            result.put("seeded", name);
        });

        TestBridge.registerAction("hud_fixture_server_state", (request, result) ->
        {
            MinecraftServer server = hudFixtureServer();
            String name = request.require("player");
            server.submit(() -> writeOxygen(result, hudFixturePlayer(server, name))).join();
        });

        TestBridge.registerAction("hud_fixture_desync", (request, result) ->
        {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player == null || !player.getName().getString().equals("Player1"))
            {
                throw new IllegalArgumentException("Desync is applied to the fixture host only");
            }
            hudFixtureServer();
            ItemStack stale = DiveGear.of(player).get(DiveGear.TANK).copy();
            if (!(stale.getItem() instanceof OxygenTankItem))
            {
                throw new IllegalArgumentException("The fixture host needs a tank in the dive gear slot");
            }
            player.setData(ModAttachments.OXYGEN.get(), new OxygenState(60));
            OxygenTankItem.setCharge(stale, 7);
            DiveGear.set(player, DiveGear.of(player).with(DiveGear.TANK, stale));
            writeOxygen(result, player);
        });
    }

    private static void setFixtureTank(ServerPlayer player, int charge, boolean gear)
    {
        ItemStack stack = ModItems.OXYGEN_TANK.toStack();
        OxygenTankItem.setCharge(stack, charge);
        if (gear)
        {
            DiveGear.set(player, DiveGear.of(player).with(DiveGear.TANK, stack));
        }
        else
        {
            player.setItemSlot(EquipmentSlot.CHEST, stack);
        }
    }

    private static MinecraftServer hudFixtureServer()
    {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null || !server.getWorldData().getLevelName().equals(HUD_FIXTURE))
        {
            throw new IllegalArgumentException("Expected the dedicated HUD test fixture");
        }
        return server;
    }

    private static ServerPlayer hudFixturePlayer(MinecraftServer server, String name)
    {
        ServerPlayer player = server.getPlayerList().getPlayerByName(name);
        if (player == null)
        {
            throw new IllegalArgumentException("No fixture player named " + name);
        }
        return player;
    }

    /**
     * Actions that let a check reach the parts of the client a keypress would otherwise be needed
     * for. The bridge cannot inject input, so without these the databank screen could only be
     * reasoned about; with them it can be opened, read back and photographed.
     *
     * <p>
     * The bridge calls an action <strong>on the client thread</strong>, so client work is done
     * here and now: handing it to {@code Minecraft.submit} and waiting would be this thread
     * waiting for itself, which froze a client once already. Server state is a different thread,
     * so that hop is real and is waited for, which keeps an {@code /action} that has returned a
     * thing that has happened.
     */
    private static void registerActions()
    {
        TestBridge.registerAction("open_databank", (request, result) ->
        {
            Minecraft.getInstance().setScreen(new DatabankScreen());
            result.put(SCREEN, screenName());
        });

        TestBridge.registerAction("close_screen", (request, result) ->
        {
            Minecraft.getInstance().setScreen(null);
            result.put(SCREEN, screenName());
        });

        TestBridge.registerAction("prepare_dive_fixture", (request, result) ->
        {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server == null || !(server.getWorldData() instanceof PrimaryLevelData world) || !world.getLevelName().equals("subnautica-p1-dive-fixture"))
            {
                throw new IllegalArgumentException("Expected the dedicated P1 dive fixture");
            }
            // This disposable world opts into experimental dimensions so the test can reopen it
            // through the normal save loader without a backup dialog.
            server.submit(() -> world.withConfirmedWarning(true)).join();
            result.put("ready", true);
        });

        // Scanning needs a right-click, which the bridge cannot send. This grants the knowledge
        // through the same Knowledge.scan the scanner calls, so what a check sets up is what
        // playing would have produced rather than a second way of writing the attachment.
        // Muting is a client setting, so a check that wants to prove silence has to be able to
        // reach it. Setting it here is the same value the watcher reads, not a second switch.
        TestBridge.registerAction("set_voice", (request, result) ->
        {
            SubnauticaConfig.VOICE_LINES.set(request.flag(ENABLED, true));
            result.put("voiceEnabled", SubnauticaConfig.VOICE_LINES.get());
        });

        TestBridge.registerAction("set_oxygen_vignette", (request, result) ->
        {
            result.put("previous", SubnauticaConfig.OXYGEN_VIGNETTE.getAsBoolean());
            SubnauticaConfig.OXYGEN_VIGNETTE.set(request.flag(ENABLED, true));
        });

        // A world holding our dimension is a world "using experimental settings", so reopening one
        // stops at Minecraft's backup dialog, which a bridged client has no mouse to answer. The
        // dive fixture solves that for its own save by name; this does it for whichever world is
        // open, so a check that wants to build an expensive world once and come back to it can.
        TestBridge.registerAction("confirm_world_warning", (request, result) ->
        {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server == null || !(server.getWorldData() instanceof PrimaryLevelData world))
            {
                result.put(ERROR, "no single player world");
                return;
            }
            server.submit(() -> world.withConfirmedWarning(true)).join();
            result.put("world", world.getLevelName());
            result.put("confirmed", true);
        });

        // P2's first done-when box is that a player can switch each part of our water off. The
        // viewport events read these values every frame, so setting one here is what a player
        // changing it in the settings screen does, not a second switch a check could pass against
        // while the real one stayed broken. Named as the config file names them.
        TestBridge.registerAction("set_render_feature", (request, result) ->
        {
            String feature = request.require("feature");
            ModConfigSpec.BooleanValue value = renderSwitch(feature);
            result.put("feature", feature);
            result.put("previous", value.getAsBoolean());
            value.set(request.flag(ENABLED, true));
            result.put(ENABLED, value.getAsBoolean());
        });

        // How many of this mod's creatures are alive near the player, by species. Natural spawning
        // is the one rule no game test can drive - the test server has no Crater to spawn into -
        // and a screenshot of an empty sea cannot tell "nothing spawned" from "it spawned behind
        // you", so a check counts them on the server instead.
        TestBridge.registerAction("fauna_census", (request, result) ->
        {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server == null)
            {
                result.put(ERROR, "no single player server");
                return;
            }
            server.submit(() -> census(server, request.integer("radius", 128), result)).join();
        });

        TestBridge.registerAction("learn_entry", (request, result) ->
        {
            ResourceLocation id = ResourceLocation.parse(request.require("entry"));
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server == null)
            {
                result.put(ERROR, "no single player server");
                return;
            }
            server.submit(() -> grant(server, id, request.integer("scans", Integer.MAX_VALUE), result)).join();
        });
    }

    private static void census(MinecraftServer server, int radius, StateBuilder result)
    {
        ServerPlayer player = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
        if (player == null)
        {
            result.put(ERROR, "no player");
            return;
        }
        Map<String, Integer> counts = new TreeMap<>();
        int total = 0;
        for (Entity entity : player.serverLevel().getEntities((Entity) null, player.getBoundingBox().inflate(radius), entity -> entity instanceof Fauna))
        {
            counts.merge(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath(), 1, Integer::sum);
            total++;
        }
        counts.forEach((species, count) -> result.put("fauna." + species, count));
        result.put("faunaTotal", total);
        result.put("faunaSpecies", String.join(",", counts.keySet()));
    }

    private static void grant(MinecraftServer server, ResourceLocation id, int scans, StateBuilder result)
    {
        ServerPlayer player = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
        if (player == null)
        {
            result.put(ERROR, "no player");
            return;
        }
        Holder.Reference<ScanEntry> entry = ScanEntries.entries(player.level()).holders().filter(holder -> holder.key().location().equals(id)).findFirst().orElse(null);
        if (entry == null)
        {
            result.put(ERROR, "no such entry");
            return;
        }
        int applied = 0;
        for (int index = 0; index < Math.min(scans, entry.value().scans()); index++)
        {
            Knowledge.scan(player, entry);
            applied++;
        }
        result.put("scans", applied);
        result.put("known", Knowledge.knows(player, entry));
    }

    /**
     * What the PDA last said, and whether it is allowed to say anything.
     *
     * <p>
     * A check cannot hear a sound, so the line that played is published instead. It is what the
     * voice actually did, not what it was asked to do, which is the rule the rest of this file
     * follows too.
     *
     * <p>
     * The tick counts and the last sampled moment look like debug noise and are kept on purpose:
     * when the voice stayed silent with every other number correct, they were what told apart "the
     * watcher never ran" from "the watcher ran and saw the change" — and the second answer put the
     * bug in the five lines between the two.
     */
    private static void writeVoice(StateBuilder state, LocalPlayer player)
    {
        state.put("voiceEnabled", SubnauticaConfig.VOICE_LINES.get());
        state.put("voiceLines", VoiceLines.lines(player.level()).size());
        state.put("lastVoiceLine", VoiceWatcher.lastLine());
        state.put("voiceTicks", VoiceWatcher.ticks());
        state.put("voiceWatchedTicks", VoiceWatcher.watchedTicks());
        state.put("voiceLastMoment", VoiceWatcher.lastMoment());
    }

    /** Where the player is, which for a mod with its own dimension is half of every question. */
    private static void writeWhere(StateBuilder state, LocalPlayer player)
    {
        state.put("dimension", player.level().dimension().location().toString());
        state.put("biome", player.level().getBiome(player.blockPosition()).unwrapKey().map(key -> key.location().toString()).orElse("unknown"));
        state.put("y", player.getY());
        writeFloor(state, player);
    }

    /**
     * What the player is swimming over.
     *
     * <p>
     * Worldgen is the one part of this mod a check can otherwise only photograph: the bridge
     * cannot read a command's chat output, and the measurement channels that work around that have
     * each produced a confident zero at least once. The seabed under the player is a fact the
     * client already holds, so a check can assert that the lava zone's floor is volcanic rock
     * instead of asking someone to look at a screenshot and agree.
     */
    private static void writeFloor(StateBuilder state, LocalPlayer player)
    {
        BlockPos cursor = player.blockPosition();
        for (int drop = 0; drop < FLOOR_SEARCH; drop++)
        {
            BlockState here = player.level().getBlockState(cursor);
            if (!here.isAir() && here.getFluidState().isEmpty())
            {
                state.put("floor", BuiltInRegistries.BLOCK.getKey(here.getBlock()).toString());
                state.put("floorY", cursor.getY());
                return;
            }
            cursor = cursor.below();
        }
        state.put("floor", "none");
    }

    private static String screenName()
    {
        return Minecraft.getInstance().screen == null ? "none" : Minecraft.getInstance().screen.getClass().getSimpleName();
    }

    /** What the PDA knows, so a check can tell an empty databank from a screen that failed to read it. */
    private static void writeDatabank(StateBuilder state, LocalPlayer player)
    {
        ScanProgress progress = Knowledge.of(player);
        state.put("entriesInRegistry", ScanEntries.entries(player.level()).size());
        state.put("entriesSeen", progress.scans().size());
        state.put("blueprints", progress.blueprints().size());
        state.put(SCREEN, screenName());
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

    private static void writeOxygen(StateBuilder state, Player player)
    {
        SurvivalTuning tuning = SubnauticaConfig.survivalTuning();
        int capacity = tuning.capacity(Respiration.level(player));
        float breath = player.getData(ModAttachments.OXYGEN.get()).breath(capacity);
        Optional<AirSource> tank = AirSources.active(player);

        state.object("oxygen", oxygen ->
        {
            oxygen.put("customOxygen", FeatureSettings.isEnabled(Feature.CUSTOM_OXYGEN, player.level()));
            oxygen.put("ambientPressure", FeatureSettings.isEnabled(Feature.AMBIENT_PRESSURE, player.level()));
            oxygen.put(BREATH, breath);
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

    /** The rendering switch a check names, or a refusal that names the ones there are. */
    private static ModConfigSpec.BooleanValue renderSwitch(String feature)
    {
        return switch (feature)
        {
            case WATER -> SubnauticaConfig.WATER;
            case "fog" -> SubnauticaConfig.FOG;
            case "lighting" -> SubnauticaConfig.LIGHTING;
            case "camera" -> SubnauticaConfig.CAMERA;
            case "apply_outside_mod_dimensions" -> SubnauticaConfig.APPLY_OUTSIDE_MOD_DIMENSIONS;
            default -> throw new IllegalArgumentException("Unknown rendering switch: " + feature + ". Expected water, fog, lighting, camera or apply_outside_mod_dimensions");
        };
    }

    private static void writeWater(StateBuilder state, LocalPlayer player)
    {
        UnderwaterRendering.AppliedFog fog = UnderwaterRendering.applied();
        state.object(WATER, water ->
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
            // What the biome asked for, before our curve darkened it. Reported as the renderer
            // received it so a check can assert the relationship between the two rather than an
            // absolute colour: vanilla blends this value for several seconds after a biome change,
            // so an absolute assertion taken straight after a teleport would be measuring a blend.
            water.put("biomeColour", String.format("#%06X", fog.biomeColour()));
            water.put("cameraRoll", UnderwaterRendering.appliedRoll());
            water.object("switches", switches ->
            {
                switches.put(WATER, SubnauticaConfig.WATER.getAsBoolean());
                switches.put("fog", SubnauticaConfig.FOG.getAsBoolean());
                switches.put("lighting", SubnauticaConfig.LIGHTING.getAsBoolean());
                switches.put("camera", SubnauticaConfig.CAMERA.getAsBoolean());
                switches.put("apply_outside_mod_dimensions", SubnauticaConfig.APPLY_OUTSIDE_MOD_DIMENSIONS.getAsBoolean());
            });
            water.object("stack", stack ->
            {
                stack.put("rendering", OptionalMods.describeRenderingStack());
                boolean iris = OptionalMods.isLoaded(OptionalMods.IRIS);
                stack.put("iris", iris);
                stack.put("sodium", OptionalMods.isLoaded(OptionalMods.SODIUM));
                stack.put("distantHorizons", OptionalMods.isLoaded(OptionalMods.DISTANT_HORIZONS));
                // Only ever asked once Iris is known to be there: IrisCompat resolves Iris's API
                // the moment it is first touched, and a run without Iris would fail on it.
                stack.put("shaderPackInUse", iris && IrisCompat.isShaderPackInUse());
                stack.put("irisApiRevision", iris ? IrisCompat.apiRevision() : -1);
            });
        });
    }
}
