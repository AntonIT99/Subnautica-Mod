package com.subnautica.entity;

import com.subnautica.config.FeatureSettings;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModSounds;
import com.subnautica.sound.CreatureVoices;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Shared base for this mod's sea life.
 *
 * <p>
 * Everything here is server-safe: the animation controller only names an animation, and the file
 * it names is read on the client by {@code DefaultedEntityGeoModel}, which derives
 * {@code animations/entity/<name>.animation.json} from the entity's registry name. A species adds
 * its goals and its attributes; it does not repeat the swimming setup.
 *
 * <p>
 * Natural spawning asks {@link FeatureSettings#spawnsNaturally} so a dimension can switch this
 * mod's fauna off, or invite one species of it, without touching spawn eggs: an egg is a player's
 * deliberate act rather than an automatic rule, and answers to no switch at all.
 */
public abstract class Fauna extends WaterAnimal implements GeoEntity
{
    /** How quickly the swim animation blends in, in ticks. Fish are never still, so it is short. */
    private static final int BLEND_TICKS = 5;
    private static final FaunaVariant[] NONE = new FaunaVariant[0];
    /** What the mod will draw and give a box to, however the config is set. */
    private static final float MIN_SIZE = 0.25F;
    private static final float MAX_SIZE = 4.0F;
    /**
     * How far round a player a species is counted for its crowd limit, in blocks: the whole range
     * natural spawning works in, so the limit is a cap per player and species. A box round the
     * spawn itself was tried first, at 48 blocks, and held where it looked while letting 40
     * bleeders fill the range round one player.
     */
    public static final double CROWD_RADIUS = 128.0;

    private static final String VARIANT_TAG = "Variant";
    private static final String SIZE_TAG = "Size";
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(Fauna.class, EntityDataSerializers.INT);

    /**
     * How large this individual is, as a multiple of its variant's ordinary size.
     *
     * <p>
     * Synced, because the client draws it and the server decides it, and saved, because a fish
     * that changed size when the world reloaded would be worse than one that never varied at
     * all. One number serves both the drawn model and the box it fills.
     */
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(Fauna.class, EntityDataSerializers.FLOAT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final RawAnimation swim;

    protected Fauna(EntityType<? extends WaterAnimal> type, Level level)
    {
        super(type, level);
        this.moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02F, 0.1F, true);
        this.lookControl = new SmoothSwimmingLookControl(this, 10);
        this.swim = RawAnimation.begin().thenLoop("animation." + registryName(type) + ".swim");
    }

    private static String registryName(EntityType<?> type)
    {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
    }

    /**
     * Whether this mod's fauna may appear here. Natural spawns answer to the dimension's feature
     * settings; a spawn egg, a command or a spawner does not, because someone asked for those.
     */
    @SuppressWarnings("java:S1172") // type and random are unused; the shape is NeoForge's SpawnPredicate.
    public static boolean canSpawn(EntityType<? extends Fauna> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random)
    {
        if (reason == MobSpawnType.NATURAL && !FeatureSettings.spawnsNaturally(type, level.getLevel().dimension()))
        {
            return false;
        }
        return level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos.above()).is(FluidTags.WATER);
    }

    /**
     * {@link #canSpawn}, and for a natural spawn also fewer than {@code crowd} of the species round
     * the nearest player. The mob caps count every creature of a category round a player, so
     * without this the few hostiles of a biome fill the whole monster cap between them.
     */
    public static <T extends Fauna> SpawnPlacements.SpawnPredicate<T> spawnRule(int crowd)
    {
        return (type, level, reason, pos, random) -> canSpawn(type, level, reason, pos, random) && !crowded(type, level, reason, pos, crowd);
    }

    /**
     * Whether a natural spawn here would make one too many round the player it spawns for, or
     * round the spawn itself if no player is in range; deliberate spawns are never crowded.
     */
    public static boolean crowded(EntityType<?> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, int crowd)
    {
        if (reason != MobSpawnType.NATURAL)
        {
            return false;
        }
        Player player = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, CROWD_RADIUS, EntitySelector.NO_SPECTATORS);
        AABB around = player != null ? player.getBoundingBox().inflate(CROWD_RADIUS) : new AABB(pos).inflate(CROWD_RADIUS);
        return level.getEntities(type, around, entity -> true).size() >= crowd;
    }

    @Override
    protected PathNavigation createNavigation(Level level)
    {
        return new WaterBoundPathNavigation(this, level);
    }

    /**
     * The donor's version this individual wears, or null for a species with only one model.
     *
     * <p>
     * The accessor is defined on this class rather than on each species, so every creature with
     * a comparison running stores it the same way and the spawn eggs can set it with one tag.
     */
    public FaunaVariant variant()
    {
        FaunaVariant[] all = variants();
        if (all.length == 0)
        {
            return null;
        }
        int id = this.entityData.get(VARIANT);
        return all[id >= 0 && id < all.length ? id : 0];
    }

    /** The donors' versions of this species, or empty once one has been chosen. */
    protected FaunaVariant[] variants()
    {
        return NONE;
    }

    /**
     * Chooses the variant for one individual when the world spawns it.
     */
    protected FaunaVariant naturalVariant()
    {
        return null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(VARIANT, 0);
        builder.define(SIZE, 1.0F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt(VARIANT_TAG, this.entityData.get(VARIANT));
        tag.putFloat(SIZE_TAG, this.entityData.get(SIZE));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        this.entityData.set(VARIANT, tag.getInt(VARIANT_TAG));
        if (tag.contains(SIZE_TAG))
        {
            setSize(tag.getFloat(SIZE_TAG));
        }
    }

    /**
     * A creature the world produced wears whatever version the server chose; one a player
     * produced wears what they asked for.
     *
     * <p>
     * Only natural and generated spawns are touched. A spawn egg carries its version in the
     * stack's entity data, and overriding that here would make every egg but one pointless -
     * which is the whole reason there is an egg per version.
     */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData group)
    {
        if (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION)
        {
            FaunaVariant chosen = naturalVariant();
            if (chosen != null)
            {
                this.entityData.set(VARIANT, chosen.ordinal());
            }
        }
        // Every spawn, egg included: which donor drew it and how big this one grew are different
        // questions, and an egg only answers the first.
        setSize(rollSize());
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    /** How large this individual is, as a multiple of its variant's ordinary size. */
    public float size()
    {
        return this.entityData.get(SIZE);
    }

    /** Sets it, within what the mod will draw, and resizes the box to match. */
    public void setSize(float size)
    {
        this.entityData.set(SIZE, Mth.clamp(size, MIN_SIZE, MAX_SIZE));
        refreshDimensions();
    }

    /**
     * A size for one individual, drawn from the server's configured spread.
     *
     * <p>
     * Two draws averaged rather than one, so the result clusters near ordinary and the extremes
     * are rare. A flat distribution would make a shoal of peepers read as a random assortment;
     * real animals of one species mostly look alike, with the odd runt and the odd big one.
     */
    private float rollSize()
    {
        float spread = SubnauticaConfig.naturalSizeVariation();
        if (spread <= 0.0F)
        {
            return 1.0F;
        }
        float draw = (this.random.nextFloat() + this.random.nextFloat()) / 2.0F;
        return 1.0F + (draw * 2.0F - 1.0F) * spread;
    }

    /**
     * Calls out, each diver in earshot hearing the recording that suits their distance.
     *
     * <p>
     * Vanilla's path plays one event into the level for everybody, which cannot do that, so the
     * ambient sound is sent per listener by {@link CreatureVoices} instead. A species with no
     * recordings falls back to vanilla and stays silent, which is right for the small fish: the
     * donor pack did not record them, and they make no sound in the game either.
     */
    @Override
    public void playAmbientSound()
    {
        callOut();
    }

    /**
     * Makes this creature heard now, in its own voice, each listener getting the take that suits
     * their distance.
     *
     * <p>
     * The same thing the ambient timer does, available to a species that has a moment worth being
     * heard at rather than an interval: the Reaper's roar is one. Keyed by the registry path, so
     * no entity class names a sound, and a species the pack never recorded falls back to vanilla
     * and stays silent.
     */
    protected void callOut()
    {
        ModSounds.voiceOf(BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath()).ifPresentOrElse(voice -> CreatureVoices.callOut(this, voice), super::playAmbientSound);
    }

    /**
     * How often one of these is heard from. Vanilla's eighty ticks is a barnyard; a reef is not
     * one, and the same animal calling every four seconds stops being a creature and becomes a
     * metronome.
     */
    @Override
    public int getAmbientSoundInterval()
    {
        return 240;
    }

    /**
     * The box this creature fills: its variant's, at this individual's size.
     *
     * <p>
     * Taken from the drawn animal rather than from the entity type, because the donors' models
     * differ in build as much as in length - mcnautica's mesmer is a flat disc where Ember's is
     * a body with wings - and because a creature that is drawn a fifth larger should be a fifth
     * harder to miss.
     */
    @Override
    public EntityDimensions getDefaultDimensions(Pose pose)
    {
        FaunaVariant variant = variant();
        if (variant == null)
        {
            return super.getDefaultDimensions(pose);
        }
        float size = this.entityData.get(SIZE);
        return EntityDimensions.scalable(variant.hitboxWidth() * size, variant.hitboxHeight() * size);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key)
    {
        super.onSyncedDataUpdated(key);
        // The variant decides the shape and the size decides how much of it, so either changing
        // means the box the client draws against is stale.
        if (SIZE.equals(key) || VARIANT.equals(key))
        {
            refreshDimensions();
        }
    }

    /**
     * What this creature plays while it swims: its variant's animation where it has one, and
     * otherwise the one named after its registry entry. Donors name their animations as they
     * please, which is why a variant gets to say.
     */
    protected RawAnimation swimAnimation()
    {
        FaunaVariant variant = variant();
        return variant != null ? variant.swim() : this.swim;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new AnimationController<>(this, "swim", BLEND_TICKS, state -> state.setAndContinue(swimAnimation())));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return this.cache;
    }
}
