package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * A predator that is not there until it is.
 *
 * <p>
 * Everything built so far can be seen coming. The stalker patrols, the mesmer draws you in from
 * sixteen blocks, the crabsnake sits in a den you can learn to avoid. The sand shark is the first
 * that is invisible while it hunts: it settles into the seabed, waits, and comes up through the
 * sand when something swims over it. The water above a sandy floor stops being empty water.
 *
 * <p>
 * The ambush is deliberately short-sighted. It will notice a diver at the full twenty-four blocks
 * of its follow range, but buried it does nothing until that diver is within six - otherwise it
 * would erupt across half a biome and the hiding would be decoration. Six blocks is close enough
 * that the first warning is the sand itself moving.
 *
 * <p>
 * It buries only over ground it could dig: sand, gravel, clay or dirt. Over stone it stays in the
 * open and behaves like any other predator, which is the honest outcome - a shark cannot hide in
 * rock, and pretending otherwise would put an invisible animal in places the player has no way to
 * read.
 */
public class Sandshark extends Fauna implements Burrower
{
    /** Ticks without anything to chase before it settles into the seabed. */
    private static final int BURY_AFTER = 200;

    /** How close a target has to be before a buried shark comes up, in blocks. */
    private static final double AMBUSH_RANGE = 6.0D;

    /** How far down it will look for a seabed to settle into, in blocks. */
    private static final int SEARCH_DEPTH = 16;

    /** How far above the floor it will still settle, in blocks. */
    private static final double SETTLE_REACH = 1.6D;

    /** The downward push it digs in with, once the navigation has brought it near the floor. */
    private static final double DIG_PUSH = 0.03D;

    /** The push it leaves the sand with, which is what makes the burst read as a burst. */
    private static final double BURST_LIFT = 0.45D;

    private static final String BURIED_TAG = "Buried";
    private static final EntityDataAccessor<Boolean> BURIED = SynchedEntityData.defineId(Sandshark.class, EntityDataSerializers.BOOLEAN);

    /** Server-side only: how long it has had nothing to chase. */
    private int idleTicks;

    public Sandshark(EntityType<? extends Sandshark> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        // Armoured rather than healthy, which is how mcnautica tells it apart from its crabsnake:
        // the same fight takes longer without the shark being able to absorb a sustained one.
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 70.0D).add(Attributes.MOVEMENT_SPEED, 1.0D).add(Attributes.ATTACK_DAMAGE, 7.0D).add(Attributes.ARMOR, 6.0D)
            .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(3, new BuryGoal());
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // No line-of-sight requirement: underwater it fails often, and a buried shark has none
        // at all - the sand is between it and everything.
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false, false));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(BURIED, false);
    }

    @Override
    public boolean isBuried()
    {
        return this.entityData.get(BURIED);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(BURIED_TAG, isBuried());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        this.entityData.set(BURIED, tag.getBoolean(BURIED_TAG));
    }

    /** Whether this is ground a shark could get into. */
    public static boolean isDiggable(BlockState state)
    {
        return state.is(BlockTags.SAND) || state.is(BlockTags.DIRT) || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY);
    }

    /**
     * The seabed under it, or null if there is none worth swimming down to.
     *
     * <p>
     * Deliberately a long way down: finding the floor and being close enough to settle into it are
     * different questions, and conflating them left the shark unable to bury unless it happened to
     * already be lying on the sand.
     */
    private BlockPos floorBelow()
    {
        BlockPos from = blockPosition();
        for (int step = 0; step <= SEARCH_DEPTH; step++)
        {
            BlockPos at = from.below(step);
            if (isDiggable(level().getBlockState(at)))
            {
                return at;
            }
        }
        return null;
    }

    @Override
    public void tick()
    {
        super.tick();
        if (level().isClientSide())
        {
            return;
        }

        LivingEntity target = getTarget();
        if (isBuried())
        {
            // Hidden means still. Without this the melee goal keeps pathing and drags the shark
            // along under the seabed, which looks like a bug and gives the ambush away.
            getNavigation().stop();
            setDeltaMovement(0.0D, Math.min(getDeltaMovement().y, 0.0D), 0.0D);
            if (target != null && distanceToSqr(target) <= AMBUSH_RANGE * AMBUSH_RANGE)
            {
                burstOut();
            }
            return;
        }
        this.idleTicks = target == null ? this.idleTicks + 1 : 0;
    }

    @Override
    public boolean hurt(DamageSource source, float amount)
    {
        boolean hit = super.hurt(source, amount);
        // Cover that survives being shot is not cover. Without this a diver with a bow could
        // stand off at ten blocks - inside its follow range, outside the six it strikes from -
        // and empty a quiver into an animal that would never come out.
        if (hit && isBuried() && !level().isClientSide())
        {
            burstOut();
        }
        return hit;
    }

    /** Settles into the seabed: the sand closes over it and it stops being a thing you can see. */
    private void bury()
    {
        this.entityData.set(BURIED, true);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        throwSand(4);
        playSound(SoundEvents.SAND_PLACE, 0.8F, 0.8F);
    }

    /** Comes up through the sand, which is the only warning anything gets. */
    private void burstOut()
    {
        this.entityData.set(BURIED, false);
        this.idleTicks = 0;
        setDeltaMovement(getDeltaMovement().add(0.0D, BURST_LIFT, 0.0D));
        hasImpulse = true;
        throwSand(24);
        // Loud and low: the sand breaking is the sound, not the animal.
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.SAND_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
    }

    /** Sand thrown up by whatever it is lying in, so the floor it chose is what the player sees. */
    private void throwSand(int count)
    {
        if (!(level() instanceof ServerLevel server))
        {
            return;
        }
        BlockPos floor = floorBelow();
        BlockState state = floor != null ? level().getBlockState(floor) : Blocks.SAND.defaultBlockState();
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), getX(), getY(), getZ(), count, getBbWidth() / 3.0D, 0.1D, getBbWidth() / 3.0D, 0.15D);
    }

    @Override
    protected RawAnimation swimAnimation()
    {
        if (isBuried() && variant() instanceof Burrowing burrowing)
        {
            return burrowing.buried();
        }
        return super.swimAnimation();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalSandsharkModels(), this.random);
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return SandsharkVariant.values();
    }

    /**
     * Waits a while with nothing to chase, then goes down and settles in.
     *
     * <p>
     * It paths to the floor rather than dropping onto it: a sand shark that sank through the
     * water column every time it lost interest would spend its life falling.
     */
    private final class BuryGoal extends Goal
    {
        private BlockPos floor;

        private BuryGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            if (isBuried() || getTarget() != null || Sandshark.this.idleTicks < BURY_AFTER)
            {
                return false;
            }
            this.floor = floorBelow();
            return this.floor != null;
        }

        @Override
        public boolean canContinueToUse()
        {
            return !isBuried() && getTarget() == null && this.floor != null;
        }

        @Override
        public void start()
        {
            getNavigation().moveTo(this.floor.getX() + 0.5D, this.floor.getY() + 1.0D, this.floor.getZ() + 0.5D, 1.0D);
        }

        @Override
        public void tick()
        {
            if (this.floor == null)
            {
                return;
            }
            if (getY() - this.floor.getY() > SETTLE_REACH)
            {
                // The navigation gets it near the seabed and then reports itself done a good two
                // blocks short - a node counts as reached once the box overlaps it, which for a
                // wide flat animal is a long way above the sand. It swims the last stretch itself.
                setDeltaMovement(getDeltaMovement().add(0.0D, -DIG_PUSH, 0.0D));
                return;
            }
            bury();
        }

        @Override
        public void stop()
        {
            this.floor = null;
        }
    }
}
