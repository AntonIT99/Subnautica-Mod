package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The shallows' commonest fish, and the first creature of the phase: harmless, edible later, and
 * the thing a player sees before anything else in the water.
 */
public class Peeper extends Fauna
{
    /** How close a player gets before it bolts, and how much faster it swims while fleeing. */
    private static final float FLEE_DISTANCE = 8.0F;
    private static final double FLEE_SPEED = 1.6D;
    private static final double FLEE_SPEED_FAR = 1.2D;

    /** Which model this one wears. Synced, because the renderer is the whole point of it. */
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(Peeper.class, EntityDataSerializers.INT);

    /** The tag a summon command sets: {@code /summon subnautica:peeper ~ ~ ~ {Variant:1}}. */
    private static final String VARIANT_TAG = "Variant";

    public Peeper(EntityType<? extends Peeper> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 3.0D).add(Attributes.MOVEMENT_SPEED, 1.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(VARIANT, PeeperVariant.FLOW.ordinal());
    }

    public PeeperVariant variant()
    {
        return PeeperVariant.byId(this.entityData.get(VARIANT));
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
     * A fish the world produced wears whatever model the server chose; one a player produced wears
     * what they asked for.
     *
     * <p>
     * Only natural and generated spawns are touched. A spawn egg carries its model in the stack's
     * entity data, and overriding that here would make two of the three eggs indistinguishable
     * from the first — which is the whole point of having three.
     */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData group)
    {
        if (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION)
        {
            this.entityData.set(VARIANT, SubnauticaConfig.naturalPeeperModel().ordinal());
        }
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    protected RawAnimation swimAnimation()
    {
        return variant().swim();
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, FLEE_DISTANCE, FLEE_SPEED, FLEE_SPEED_FAR));
        this.goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0D, 10));
    }
}
