package com.subnautica.world;

import com.subnautica.Subnautica;
import com.subnautica.config.FeatureSettings;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Set;

/**
 * Spawns the species a server has invited into a dimension that is not ours.
 *
 * <p>
 * Our creatures live in our biomes' spawn lists, and the Overworld's biomes are Minecraft's: no
 * entry of ours is in them, so {@code natural_spawns} on its own opens a gate with nothing behind
 * it. The obvious fix is a biome modifier that adds our species to the vanilla ocean, and it is
 * the wrong one. Vanilla picks one entry from a biome's weighted list per attempt and then asks
 * whether it may spawn; an entry that is refused costs that attempt, so a modifier would quietly
 * thin out Minecraft's own fish for everyone who installs the mod and opts into nothing. P0's
 * promise is that an unmodified world stays unmodified, and "unless you count the cod" is not
 * that promise.
 *
 * <p>
 * So invited species are spawned here instead, and nothing happens at all while none are invited.
 * Every two seconds each player has a few positions tried round them, in water, out of the way,
 * and a species is offered for each. What decides whether it may stand there is the same
 * {@link SpawnPlacements} rule natural spawning uses, which is what keeps one answer to "may this
 * creature be here": the water check, the floor check for a walker, the feature gate and the crowd
 * limit are the creature's own, not written again here. The crowd limit is also what keeps a sea
 * from filling up, since this asks again every two seconds and never counts a population itself.
 *
 * <p>
 * Leviathans are not spawned here even when invited: {@link LeviathanSpawner} puts those down by
 * hand, once, where the game has them, and a Reaper appearing at a swimmer's shoulder because a
 * line of config named it would be a different animal.
 */
public final class GuestSpawner
{
    /** How often a round of attempts is made, in ticks. Two seconds, as the leviathans' is. */
    private static final int INTERVAL = 40;
    /** Nearest a guest is put: far enough that nobody watches one appear. */
    private static final int NEAREST = 24;
    /** Furthest: inside what a client is sent, so it is there when the player arrives. */
    private static final int FURTHEST = 80;
    /**
     * Positions tried per player per round. Two, because the crowd limit decides where it ends and
     * this only decides how fast it gets there. At six a sea went from empty to its limit of
     * twenty-four peepers in about ten seconds, which reads as an infestation arriving rather than
     * a place being lived in; a reef at home fills in forty seconds to two and a half minutes, and
     * two attempts puts a guest in the same range.
     */
    private static final int ATTEMPTS = 2;

    private GuestSpawner()
    {}

    public static void register(IEventBus gameEventBus)
    {
        gameEventBus.addListener(LevelTickEvent.Post.class, GuestSpawner::onLevelTick);
    }

    private static void onLevelTick(LevelTickEvent.Post event)
    {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % INTERVAL != 0)
        {
            return;
        }
        Set<String> invited = FeatureSettings.speciesOptedIn(level.dimension());
        if (invited.isEmpty())
        {
            return;
        }
        String[] species = invited.toArray(new String[0]);
        for (ServerPlayer player : level.players())
        {
            for (int attempt = 0; attempt < ATTEMPTS; attempt++)
            {
                offer(level, player, species[level.getRandom().nextInt(species.length)]);
            }
        }
    }

    /** One position, one species, one answer from that species' own spawn rule. */
    private static void offer(ServerLevel level, ServerPlayer player, String species)
    {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(Subnautica.id(species)).orElse(null);
        if (type == null || isPlacedByHand(species))
        {
            return;
        }
        BlockPos at = waterNear(level, player);
        if (at != null && mayStandThere(type, level, at))
        {
            type.spawn(level, at, MobSpawnType.NATURAL);
        }
    }

    /**
     * A position in the water column round a player, or null where there is no column to speak of.
     * Half the tries sit on the floor, because a crawler is only allowed to spawn standing on
     * something and a column picked at random is almost never the one block above the seabed.
     */
    private static BlockPos waterNear(ServerLevel level, ServerPlayer player)
    {
        RandomSource random = level.getRandom();
        double angle = random.nextDouble() * Math.TAU;
        int away = NEAREST + random.nextInt(FURTHEST - NEAREST);
        int x = player.getBlockX() + (int) Math.round(Math.cos(angle) * away);
        int z = player.getBlockZ() + (int) Math.round(Math.sin(angle) * away);
        if (!level.hasChunkAt(new BlockPos(x, level.getSeaLevel(), z)))
        {
            return null;
        }
        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
        int surface = level.getSeaLevel() - 1;
        if (floor >= surface)
        {
            return null;
        }
        int y = random.nextBoolean() ? floor : floor + random.nextInt(surface - floor);
        return new BlockPos(x, y, z);
    }

    /**
     * Whether the species' own spawn rule allows it here, asked exactly as natural spawning asks.
     * The cast is safe and unavoidable: the registry hands out a wildcard type and the rule is
     * declared on the type's own parameter, which is the entity it spawns.
     */
    @SuppressWarnings("unchecked")
    private static boolean mayStandThere(EntityType<?> type, ServerLevel level, BlockPos at)
    {
        return SpawnPlacements.checkSpawnRules((EntityType<Entity>) type, level, MobSpawnType.NATURAL, at, level.getRandom());
    }

    /** The leviathans, which have their own placement and are never spawned round a player. */
    private static boolean isPlacedByHand(String species)
    {
        return species.endsWith("leviathan") || species.startsWith("sea_emperor");
    }

}
