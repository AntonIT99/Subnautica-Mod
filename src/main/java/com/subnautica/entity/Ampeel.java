package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModSounds;
import com.subnautica.sound.CreatureVoices;

import net.minecraft.Util;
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
import net.minecraft.world.phys.AABB;

/**
 * An eel that does not need to reach you.
 *
 * <p>
 * Every creature here so far has had to arrive before it could do anything. The ampeel
 * discharges, and the water carries it: everything living within six blocks takes the hit at
 * once. That is the new thing about this rung, and it is why a diver cannot simply back away
 * from one the way they can from a stalker.
 *
 * <p>
 * Both donors that implement the discharge agree on six blocks and disagree on everything else.
 * {@code mcnautica}, the hand-written one, deals three points of lightning damage to what is in
 * the water with it; {@code se} deals eight points of magic damage plus slowness, weakness,
 * nausea and a knockback, every four seconds. The first is taken. Eight points on repeat from a
 * creature that also bites for five is not a predator, it is a drowning, and this one already
 * has sixty health to chew through.
 *
 * <p>
 * The discharge only touches what is in the water, as {@code mcnautica} has it. Electricity
 * spreading through the sea and stopping at the surface is the one piece of physics the donors
 * bothered with, and it is worth keeping.
 */
public class Ampeel extends Fauna
{
    /** Both donors use six blocks. The reach is the creature's whole point, so it is not reduced. */
    private static final double SHOCK_RADIUS = 6.0D;

    /** Four seconds between discharges, from {@code se}; long enough to swim out of reach. */
    private static final int SHOCK_INTERVAL = 80;

    /** {@code mcnautica}'s figure. {@code se}'s eight, on this interval, is simply lethal. */
    private static final float SHOCK_DAMAGE = 3.0F;

    private int shockCooldown;

    public Ampeel(EntityType<? extends Ampeel> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60.0D).add(Attributes.MOVEMENT_SPEED, 1.0D).add(Attributes.ATTACK_DAMAGE, 5.0D).add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return AmpeelVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalAmpeelModels(), this.random);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2D, true));
        this.goalSelector.addGoal(3, new RandomSwimmingGoal(this, 1.0D, 40));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true, false));
    }

    @Override
    public void tick()
    {
        super.tick();
        if (level().isClientSide())
        {
            return;
        }
        if (this.shockCooldown > 0)
        {
            this.shockCooldown--;
            return;
        }
        // Only when something it means to hurt is in reach: an ampeel alone in the dark is not
        // firing off its one trick every four seconds for nobody.
        LivingEntity target = getTarget();
        if (target != null && target.isAlive() && distanceTo(target) <= SHOCK_RADIUS)
        {
            discharge();
            this.shockCooldown = SHOCK_INTERVAL;
        }
    }

    /** Hits everything living in the water within reach, itself and its own kind excepted. */
    private void discharge()
    {
        AABB reach = getBoundingBox().inflate(SHOCK_RADIUS);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, reach))
        {
            if (victim == this || victim instanceof Ampeel || !victim.isInWater() || distanceTo(victim) > SHOCK_RADIUS)
            {
                continue;
            }
            victim.hurt(damageSources().lightningBolt(), SHOCK_DAMAGE);
        }
        CreatureVoices.callOut(this, ModSounds.AMPEEL_DISCHARGE);
    }

    /** How far the discharge carries, so a test can ask without knowing the number. */
    public static double shockRadius()
    {
        return SHOCK_RADIUS;
    }
}
