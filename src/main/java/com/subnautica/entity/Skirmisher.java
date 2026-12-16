package com.subnautica.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * A small hunter that bites and leaves: the biter and the blighter.
 *
 * <p>
 * It does not stay to trade blows. After every bite it breaks off and swims clear for two seconds
 * before coming round again, and anything that hurts it sends it off for eight. Both figures are
 * the game's own - a biter or a blighter bites at most once every two seconds, and swims away for
 * eight after taking any damage - and they are also what the donors arrived at: the 4546B map's
 * biter flees after nine bites in ten, and {@code mcnautica}'s pack fish run for 160 ticks when
 * hurt. A diver who fights back scatters the one they hit instead of standing in a cloud of teeth.
 *
 * <p>
 * A species that {@link #huntsInPacks() hunts in packs} adds two things. It keeps with its own
 * kind through {@link ShoalGoal}, as the boomerang does, and when one of a pack finds something to
 * hunt, every idle member within {@link #PACK_RANGE} takes the same target, so a diver noticed by
 * one is set upon by all. The break after each bite is then what keeps a pack fair: its bites come
 * in turns rather than all at once. The biter hunts this way; the blighter, which the game calls
 * more solitary, does not.
 */
public abstract class Skirmisher extends Fauna
{
    /** How far apart two of a pack can be and still hunt together, in blocks. */
    static final double PACK_RANGE = 12.0D;

    /** How close it keeps to the leader while there is nothing to hunt. */
    private static final double PACK_SPACING = 2.5D;

    /** How long it swims clear after landing a bite, and after taking a hit, in ticks. */
    static final int BITE_RETREAT = 40;
    static final int HURT_RETREAT = 160;

    /** How far it tries to put itself from what it is leaving, in blocks. */
    private static final int RETREAT_DISTANCE = 10;
    private static final int RETREAT_HEIGHT = 6;

    private static final double ATTACK_SPEED = 1.3D;
    private static final double RETREAT_SPEED = 1.4D;

    /** Searching for prey every tick would be waste; vanilla's own default is ten. */
    private static final int TARGET_INTERVAL = 10;

    @Nullable
    private Vec3 retreatFrom;
    private int retreatLeft;

    protected Skirmisher(EntityType<? extends Skirmisher> type, Level level)
    {
        super(type, level);
    }

    /**
     * The attributes every skirmisher has, with the four numbers a species chooses.
     *
     * <p>
     * The follow range is wider than either species' sight, so a target it has once noticed is
     * chased further than it could have been seen from: the sight decides who starts a hunt, not
     * how long it lasts.
     */
    protected static AttributeSupplier.Builder hunterAttributes(double health, double speed, double damage, double armour)
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.ATTACK_DAMAGE, damage).add(Attributes.ARMOR, armour)
            .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    /** How far off it notices a diver, in blocks. */
    protected abstract double sightRange();

    /**
     * Whether it keeps with its own kind and shares its quarry with them.
     *
     * <p>
     * Asked while the goals are registered, which happens inside the entity's constructor, so an
     * answer must be a constant rather than anything read from the creature's own fields.
     */
    protected abstract boolean huntsInPacks();

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        // Retreat outranks the attack, so a bite is always followed by a break however close the
        // target still is; both want MOVE, and the higher priority takes it.
        this.goalSelector.addGoal(0, new RetreatGoal());
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, ATTACK_SPEED, true));
        if (huntsInPacks())
        {
            this.goalSelector.addGoal(3, new ShoalGoal(this, PACK_RANGE, PACK_SPACING, 1.1D));
        }
        this.goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0D, 40));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // No line of sight asked for, as for the bleeder and for the reason it found: in murky
        // water the check fails often enough that a hunter never starts. A diver out of the water
        // is not hunted at all, which mcnautica's pack fish ask too.
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, TARGET_INTERVAL, false, false, this::inSight));
    }

    private boolean inSight(LivingEntity prey)
    {
        double sight = sightRange();
        return prey.isInWater() && distanceToSqr(prey) <= sight * sight;
    }

    /**
     * Takes a target, and passes it to the rest of the pack when this is the start of a hunt and
     * the species hunts in packs at all.
     *
     * <p>
     * Only a hunter that had no target passes one on, and only to mates that have none, so a pack
     * agrees on its first quarry rather than each member dragging the others to whatever it last
     * saw. The handover recurses through the mates, which is what lets a long straggling pack
     * join in without any one fish reaching all of it.
     */
    @Override
    public void setTarget(@Nullable LivingEntity target)
    {
        boolean starting = getTarget() == null;
        super.setTarget(target);
        // Read back rather than trusted: the change-target event may have refused it.
        if (starting && target != null && getTarget() == target && huntsInPacks() && !level().isClientSide())
        {
            rally(target);
        }
    }

    private void rally(LivingEntity target)
    {
        for (Skirmisher mate : level().getEntitiesOfClass(getClass(), getBoundingBox().inflate(PACK_RANGE), mate -> mate != this && mate.isAlive() && mate.getTarget() == null))
        {
            mate.setTarget(target);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target)
    {
        boolean bit = super.doHurtTarget(target);
        if (bit)
        {
            retreat(target.position(), BITE_RETREAT);
        }
        return bit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount)
    {
        boolean hurt = super.hurt(source, amount);
        Entity attacker = source.getEntity();
        if (hurt && attacker != null && isAlive())
        {
            retreat(attacker.position(), HURT_RETREAT);
        }
        return hurt;
    }

    /** Swims away from {@code from} for at least {@code ticks}; a longer retreat already running stands. */
    void retreat(Vec3 from, int ticks)
    {
        this.retreatFrom = from;
        this.retreatLeft = Math.max(this.retreatLeft, ticks);
    }

    /** Whether it is breaking off rather than hunting. */
    public boolean isRetreating()
    {
        return this.retreatLeft > 0;
    }

    @Override
    public void tick()
    {
        super.tick();
        if (!level().isClientSide() && this.retreatLeft > 0)
        {
            this.retreatLeft--;
        }
    }

    /**
     * Swims clear of whatever it bit or whatever bit it, keeping its target for when it comes back.
     *
     * <p>
     * Through the navigation to a point picked away from the threat, which is how vanilla's own
     * fleeing goal works for fish; steering the move control straight would barely move a
     * {@link Fauna}, which the crabsnake found the slow way.
     */
    private class RetreatGoal extends Goal
    {
        /** Ticks between fresh points to swim to, so a blocked one does not strand it. */
        private static final int REPATH = 10;

        private int untilRepath;

        RetreatGoal()
        {
            setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            return Skirmisher.this.retreatLeft > 0 && Skirmisher.this.retreatFrom != null;
        }

        @Override
        public boolean canContinueToUse()
        {
            return canUse();
        }

        @Override
        public void start()
        {
            this.untilRepath = 0;
        }

        @Override
        public void stop()
        {
            Skirmisher.this.getNavigation().stop();
        }

        @Override
        public void tick()
        {
            Vec3 from = Skirmisher.this.retreatFrom;
            if (from == null || this.untilRepath-- > 0)
            {
                return;
            }
            this.untilRepath = adjustedTickDelay(REPATH);
            Vec3 away = DefaultRandomPos.getPosAway(Skirmisher.this, RETREAT_DISTANCE, RETREAT_HEIGHT, from);
            if (away != null)
            {
                Skirmisher.this.getNavigation().moveTo(away.x, away.y, away.z, RETREAT_SPEED);
            }
        }
    }
}
