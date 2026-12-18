package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModSounds;
import com.subnautica.sound.CreatureVoices;

import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * A predator that holds a place rather than a grudge.
 *
 * <p>
 * Everything built here so far goes somewhere: the stalker patrols, the bleeder hunts, the mesmer
 * reaches sixteen blocks for whoever swims past. The crabsnake does none of that. It takes the
 * spot it was born in as a den, never willingly leaves it, and attacks what comes close - by
 * throwing itself forward, which is the only fast thing about it.
 *
 * <p>
 * That makes it the first creature in the mod you can simply walk away from, and the first whose
 * danger is a <em>place</em> on the map rather than a thing roaming it. Swim forty blocks from
 * its den and it stops caring; the water past that point is as safe as it was before.
 *
 * <p>
 * It also knows when it is losing. Thirty damage in one fight and it breaks off and sulks in its
 * den for a quarter of a minute, so the way past a crabsnake is to hurt it, not to kill it - and
 * with a hundred health and armour, killing it is the slower plan by far.
 *
 * <p>
 * All of this is {@code mcnautica}'s design, read from the only hand-written crabsnake among the
 * donors. The numbers are scaled to this mod's ladder: its three hundred health and ten damage
 * belong to a roster where the sand shark has two hundred and fifty.
 */
public class Crabsnake extends Fauna
{
    /** How far from its den it will follow something before losing interest. */
    private static final double LEASH = 40.0D;

    /** Close enough to the den to count as home. */
    private static final double HOME = 3.0D;

    /** Ticks of thrust when a target first appears, and how hard that thrust is. */
    private static final int LUNGE_TICKS = 25;
    private static final double LUNGE = 0.12D;

    /** Damage taken in one fight before it gives up, and how long it then sulks. */
    private static final float MORALE = 30.0F;
    private static final int SULK = 300;

    @Nullable
    private Vec3 den;
    @Nullable
    private LivingEntity lastTarget;
    private int lungeLeft;
    private int sulkLeft;
    private float fightDamage;

    public Crabsnake(EntityType<? extends Crabsnake> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100.0D).add(Attributes.MOVEMENT_SPEED, 1.0D).add(Attributes.ATTACK_DAMAGE, 8.0D).add(Attributes.ARMOR, 4.0D)
            .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return CrabsnakeVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalCrabsnakeModels(), this.random);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        // No wandering goal on purpose: a crabsnake that drifts off is not a crabsnake. Going
        // home is the only thing it does when nothing is near.
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(3, new GoHomeGoal());
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // No line-of-sight requirement, as for the bleeder: asking one for it left a crabsnake
        // that watched a diver hang eight blocks off its den for a hundred ticks and did
        // nothing. An animal that lives in a hole in a reef does not get a clear view out of it,
        // and this one cannot follow anyone far enough for that to matter.
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false, false));
    }

    @Override
    public void tick()
    {
        super.tick();
        if (level().isClientSide())
        {
            return;
        }

        if (this.den == null)
        {
            // Wherever it first found itself: put there by the world or by a spawn egg, the
            // rule is the same, and a saved den is read back before this ever runs.
            this.den = position();
        }

        if (this.sulkLeft > 0)
        {
            this.sulkLeft--;
            setTarget(null);
            return;
        }

        LivingEntity target = getTarget();
        if (target != null && target.position().distanceTo(this.den) > LEASH)
        {
            setTarget(null);
            target = null;
        }

        if (target != null && target != this.lastTarget)
        {
            this.lungeLeft = LUNGE_TICKS;
            CreatureVoices.callOut(this, ModSounds.CRABSNAKE_GROWL);
        }
        this.lastTarget = target;

        if (target == null)
        {
            // The count is per fight, not per lifetime: walking away lets it recover its nerve.
            this.fightDamage = 0.0F;
            return;
        }

        if (this.lungeLeft > 0)
        {
            this.lungeLeft--;
            Vec3 towards = target.position().add(0.0D, target.getBbHeight() / 2.0D, 0.0D).subtract(position()).normalize();
            setDeltaMovement(getDeltaMovement().add(towards.scale(LUNGE)));
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount)
    {
        boolean hurt = super.hurt(source, amount);
        if (hurt)
        {
            this.fightDamage += amount;
            if (this.fightDamage >= MORALE)
            {
                this.fightDamage = 0.0F;
                this.sulkLeft = SULK;
                setTarget(null);
            }
        }
        return hurt;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        if (this.den != null)
        {
            tag.putDouble("DenX", this.den.x);
            tag.putDouble("DenY", this.den.y);
            tag.putDouble("DenZ", this.den.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        if (tag.contains("DenX"))
        {
            this.den = new Vec3(tag.getDouble("DenX"), tag.getDouble("DenY"), tag.getDouble("DenZ"));
        }
    }

    /** Where it considers home, once it has decided. For tests and for the goal below. */
    @Nullable
    public Vec3 den()
    {
        return this.den;
    }

    /** Whether it has broken off a fight and is keeping to its den. */
    public boolean isSulking()
    {
        return this.sulkLeft > 0;
    }

    /**
     * Swims back to the den whenever there is nothing to fight and it has drifted off it.
     *
     * <p>
     * Through the navigation rather than straight at the move control. {@link Fauna} swims with a
     * {@code SmoothSwimmingMoveControl} set to a small in-water factor, and steering that
     * directly moved the animal so little that a test which carried one five blocks off watched
     * it sit there. The navigation also paths around whatever is in the way, which a den at the
     * back of a reef needs in any case.
     */
    private class GoHomeGoal extends Goal
    {
        /** Ticks between asking for a fresh path, so a blocked one does not strand it. */
        private static final int REPATH = 40;

        private int sinceRepath;

        GoHomeGoal()
        {
            setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            Vec3 home = Crabsnake.this.den;
            return home != null && Crabsnake.this.getTarget() == null && Crabsnake.this.position().distanceToSqr(home) > HOME * HOME;
        }

        @Override
        public boolean canContinueToUse()
        {
            return canUse();
        }

        @Override
        public void start()
        {
            this.sinceRepath = REPATH;
        }

        @Override
        public void stop()
        {
            Crabsnake.this.getNavigation().stop();
        }

        @Override
        public void tick()
        {
            Vec3 home = Crabsnake.this.den;
            if (home == null)
            {
                return;
            }
            if (++this.sinceRepath >= REPATH)
            {
                this.sinceRepath = 0;
                Crabsnake.this.getNavigation().moveTo(home.x, home.y, home.z, 1.0D);
            }
        }
    }
}
