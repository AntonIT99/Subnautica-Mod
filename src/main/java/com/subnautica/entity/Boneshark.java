package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The armoured shark of the grand reef, which charges whatever it sees.
 *
 * <p>
 * The game has it charge a diver it has spotted, screeching, fast enough to catch one; chase
 * smaller fish such as peepers and boomerangs; and go for its own kind. So it hunts players and
 * prey fish alike, and once a target is between six and twenty-two blocks off and in sight it
 * screeches and throws itself at it for a second and a half - {@code mcnautica}'s burst - before
 * the ordinary chase takes over again. A diver who circles out of its sight loses it, as the
 * game's advice to swim in circles expects. A fellow boneshark it only butts: one bite and it lets
 * go, since a grand reef in which every pair fought to the death would soon have none.
 *
 * <p>
 * Each bite is the game's thirty of a diver's hundred, six of Minecraft's twenty. The game gives
 * it two hundred health, two thirds of the stalker's three hundred, and thirty-five keeps that
 * against this mod's stalker of fifty. Its bony plates are worth six armour, between
 * {@code subnautica_flow}'s none, which ignores them, and {@code se}'s twenty, which would turn a
 * knife.
 */
public class Boneshark extends Fauna
{
    private static final float BITE = 6.0F;
    private static final double SIGHT = 24.0D;
    private static final double CHARGE_NEAREST = 6.0D;
    private static final double CHARGE_FURTHEST = 22.0D;
    private static final int CHARGE_TICKS = 30;
    private static final double CHARGE_PUSH = 0.06D;
    private static final int CHARGE_COOLDOWN = 140;
    /** How rarely it looks round for one of its own to butt, as a target search interval. */
    private static final int RIVAL_INTERVAL = 600;
    private static final double RIVAL_RANGE = 10.0D;

    private int charging;
    private int chargeCooldown = CHARGE_COOLDOWN / 2;

    public Boneshark(EntityType<? extends Boneshark> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 35.0D).add(Attributes.ARMOR, 6.0D).add(Attributes.MOVEMENT_SPEED, 1.1D).add(Attributes.ATTACK_DAMAGE, BITE)
            .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3D, false));
        this.goalSelector.addGoal(3, new RandomSwimmingGoal(this, 1.0D, 30));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, target -> distanceTo(target) <= SIGHT));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, PreyFish.class, 40, true, false, target -> distanceTo(target) <= SIGHT));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Boneshark.class, RIVAL_INTERVAL, true, false, target -> distanceTo(target) <= RIVAL_RANGE));
    }

    /** Whether it is in the middle of a charge, thrown at its target faster than it can swim. */
    public boolean isCharging()
    {
        return this.charging > 0;
    }

    @Override
    public void tick()
    {
        super.tick();
        if (!(level() instanceof ServerLevel server))
        {
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive())
        {
            this.charging = 0;
            return;
        }
        if (this.charging > 0)
        {
            this.charging--;
            Vec3 towards = target.getEyePosition().subtract(position().add(0.0D, getBbHeight() / 2.0D, 0.0D)).normalize();
            setDeltaMovement(getDeltaMovement().add(towards.scale(CHARGE_PUSH)));
            getLookControl().setLookAt(target);
            return;
        }
        if (this.chargeCooldown > 0)
        {
            this.chargeCooldown--;
            return;
        }
        double distance = distanceTo(target);
        if (distance > CHARGE_NEAREST && distance < CHARGE_FURTHEST && getSensing().hasLineOfSight(target))
        {
            this.charging = CHARGE_TICKS;
            this.chargeCooldown = CHARGE_COOLDOWN;
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.5F, 1.4F);
        }
    }

    /** A bite ends a charge, and ends a quarrel with one of its own. */
    @Override
    public boolean doHurtTarget(Entity target)
    {
        boolean hit = super.doHurtTarget(target);
        if (hit)
        {
            this.charging = 0;
            if (target instanceof Boneshark)
            {
                setTarget(null);
            }
        }
        return hit;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return BonesharkVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalBonesharkModels(), this.random);
    }
}
