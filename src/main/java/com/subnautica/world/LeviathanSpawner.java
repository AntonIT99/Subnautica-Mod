package com.subnautica.world;

import com.subnautica.Subnautica;
import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.entity.GhostLeviathan;
import com.subnautica.entity.Leviathan;
import com.subnautica.entity.ReefbackLeviathan;
import com.subnautica.world.crater.LeviathanPlacements;
import com.subnautica.world.crater.LeviathanPlacements.Placement;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.saveddata.SavedData;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;

/**
 * Puts each leviathan down where the game has it, once.
 *
 * <p>
 * The game places its leviathans by hand and does not replace one that dies, so they cannot come
 * from the biomes' spawn lists, which refill. Instead, every two seconds, each placement near a
 * player is looked at: if its ground is loaded and it has never been put down in this world, it is
 * put down now and remembered. What is remembered is the placement and not the animal, so a
 * Reaper that is killed leaves its place empty for good, as the game's does.
 *
 * <p>
 * It answers to {@link Feature#NATURAL_SPAWNS} like every other creature the world produces, and
 * only ever runs in the Crater. The game's places are in its own terrain, and this mod's caves are
 * laid out rather than copied, so a place that is rock here is moved to the nearest open water
 * within reach; one with none is left for a later look rather than given up on. So is one whose
 * model has not been imported yet.
 */
public final class LeviathanSpawner
{
    /** How often the placements are looked at, in ticks. */
    private static final int INTERVAL = 40;
    /** How near a player a placement is put down: inside what a client is sent, well outside what it sees under water. */
    private static final int RANGE = 160;
    /** How far from its place open water is looked for when the place itself is rock. */
    private static final int SEARCH = 24;
    private static final int SEARCH_STEP = 4;
    private static final String DATA_NAME = "subnautica_leviathans";
    private static final String JUVENILE = "_juvenile";
    private static final String BABY = "_baby";

    private LeviathanSpawner()
    {}

    public static void register(IEventBus gameEventBus)
    {
        gameEventBus.addListener(LevelTickEvent.Post.class, LeviathanSpawner::onLevelTick);
    }

    private static void onLevelTick(LevelTickEvent.Post event)
    {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != CraterDimension.CRATER || level.getGameTime() % INTERVAL != 0
            || !FeatureSettings.isEnabled(Feature.NATURAL_SPAWNS, level))
        {
            return;
        }
        Placed placed = level.getDataStorage().computeIfAbsent(Placed.FACTORY, DATA_NAME);
        for (ServerPlayer player : level.players())
        {
            int copyX = LeviathanPlacements.copyOf(player.getBlockX());
            int copyZ = LeviathanPlacements.copyOf(player.getBlockZ());
            for (Placement placement : LeviathanPlacements.all())
            {
                BlockPos at = placement.in(copyX, copyZ);
                long key = placement.key(copyX, copyZ);
                if (isNear(player.blockPosition(), at) && !placed.keys.contains(key) && level.isLoaded(at) && place(level, placement, at))
                {
                    placed.keys.add(key);
                    placed.setDirty();
                }
            }
        }
    }

    /** Whether a placement is close enough to a player to be put down, counted across the ground. */
    static boolean isNear(BlockPos player, BlockPos placement)
    {
        long dx = (long) player.getX() - placement.getX();
        long dz = (long) player.getZ() - placement.getZ();
        return dx * dx + dz * dz <= (long) RANGE * RANGE;
    }

    /** The registry id a placement's species is one of: the young of a species share its type. */
    static String typeOf(String species)
    {
        for (String young : new String[]{JUVENILE, BABY})
        {
            if (species.endsWith(young))
            {
                return species.substring(0, species.length() - young.length());
            }
        }
        return species;
    }

    private static boolean place(ServerLevel level, Placement placement, BlockPos at)
    {
        BlockPos water = openWaterNear(level, at);
        if (water == null)
        {
            return false;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(Subnautica.id(typeOf(placement.species())));
        Entity entity = type.create(level);
        if (!(entity instanceof Leviathan leviathan))
        {
            Subnautica.LOGGER.warn("leviathans.txt names {}, which is not a leviathan of this mod", placement.species());
            // Remembered all the same, or it would be tried and logged every two seconds for ever.
            return true;
        }
        leviathan.moveTo(water.getX() + 0.5, water.getY(), water.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        leviathan.setHome(water);
        leviathan.finalizeSpawn(level, level.getCurrentDifficultyAt(water), MobSpawnType.NATURAL, null);
        if (!Leviathan.isImported(leviathan.variant()))
        {
            // Not remembered: it is put down the first time it is looked at after its model is there.
            // Until then it would be a hunter nobody could see.
            leviathan.discard();
            return false;
        }
        if (leviathan instanceof GhostLeviathan ghost && placement.species().endsWith(JUVENILE))
        {
            ghost.setJuvenile();
        }
        if (leviathan instanceof ReefbackLeviathan reefback && placement.species().endsWith(BABY))
        {
            reefback.setYoung();
        }
        return level.addFreshEntity(leviathan);
    }

    /** The place itself if it is water, or else the nearest water round it on a coarse grid. */
    private static BlockPos openWaterNear(ServerLevel level, BlockPos at)
    {
        BlockPos best = null;
        double nearest = Double.MAX_VALUE;
        for (BlockPos candidate : BlockPos.betweenClosed(at.offset(-SEARCH, -SEARCH, -SEARCH), at.offset(SEARCH, SEARCH, SEARCH)))
        {
            boolean onGrid = (candidate.getX() - at.getX()) % SEARCH_STEP == 0 && (candidate.getY() - at.getY()) % SEARCH_STEP == 0 && (candidate.getZ() - at.getZ()) % SEARCH_STEP == 0;
            double distance = candidate.distSqr(at);
            if (onGrid && distance < nearest && level.isLoaded(candidate) && level.getFluidState(candidate).is(FluidTags.WATER) && level.getFluidState(candidate.above()).is(FluidTags.WATER))
            {
                best = candidate.immutable();
                nearest = distance;
            }
        }
        return best;
    }

    /** Which placements this world has already put down. */
    private static final class Placed extends SavedData
    {
        private static final String TAG = "Placed";
        private static final Factory<Placed> FACTORY = new Factory<>(Placed::new, Placed::load, null);

        private final LongSet keys = new LongOpenHashSet();

        private static Placed load(CompoundTag tag, HolderLookup.Provider registries)
        {
            Placed placed = new Placed();
            for (long key : tag.getLongArray(TAG))
            {
                placed.keys.add(key);
            }
            return placed;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries)
        {
            tag.putLongArray(TAG, this.keys.toLongArray());
            return tag;
        }
    }
}
