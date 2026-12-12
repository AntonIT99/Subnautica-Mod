package com.subnautica.entity;

import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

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
 * Natural spawning passes {@link Feature#NATURAL_SPAWNS} so a dimension can switch this mod's
 * fauna off without switching off spawn eggs, which are a player's deliberate act rather than an
 * automatic rule.
 */
public abstract class Fauna extends WaterAnimal implements GeoEntity
{
    /** How quickly the swim animation blends in, in ticks. Fish are never still, so it is short. */
    private static final int BLEND_TICKS = 5;
    private static final FaunaVariant[] NONE = new FaunaVariant[0];
    private static final String VARIANT_TAG = "Variant";
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(Fauna.class, EntityDataSerializers.INT);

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
        if (reason == MobSpawnType.NATURAL && !FeatureSettings.isEnabled(Feature.NATURAL_SPAWNS, level.getLevel()))
        {
            return false;
        }
        return level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos.above()).is(FluidTags.WATER);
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
     * Which version the world gives a creature it spawns itself. A species with a comparison
     * running reads its own config setting; one without a comparison has nothing to choose.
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
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt(VARIANT_TAG, this.entityData.get(VARIANT));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        this.entityData.set(VARIANT, tag.getInt(VARIANT_TAG));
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
        FaunaVariant chosen = naturalVariant();
        if (chosen != null && (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION))
        {
            this.entityData.set(VARIANT, chosen.ordinal());
        }
        return super.finalizeSpawn(level, difficulty, reason, group);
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
