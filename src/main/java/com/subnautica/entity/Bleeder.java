package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModSounds;
import com.subnautica.sound.CreatureVoices;

import net.minecraft.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The first creature in this mod that bites back.
 *
 * <p>
 * A bleeder hunts the player rather than fleeing, which is the whole difference from the peeper
 * and the reason it comes next: the phase builds creatures in ascending order of danger because
 * the AI gets harder in the same direction.
 *
 * <p>
 * The numbers are the donors', which agree closely: {@code se} gives it 3 health and 1 damage,
 * {@code subnautica_flow} 4 and 2. The higher pair is taken, because a creature that is only a
 * nuisance teaches a diver nothing. Speed is ours - the donors' figures are MCreator defaults
 * that mean different things under a different move control.
 *
 * <p>
 * What is not built is the latch. In Subnautica a bleeder attaches and drains, and all three
 * donors model that: {@code subnautica_flow} rides the player and applies Wither, Ember has a
 * whole {@code sucking} animation for it. Doing it properly means riding and a drain of our own,
 * and it is left out rather than half-done.
 */
public class Bleeder extends Fauna
{
    /** How close it swims before striking, as a multiple of its speed. The donors agree on 1.2. */
    private static final double ATTACK_SPEED = 1.2D;

    /** A bite is heard about as far as a bitten diver can see. */
    private static final double BITE_HEARD_FOR = 16.0D;

    public Bleeder(EntityType<? extends Bleeder> type, Level level)
    {
        super(type, level);
    }

    @Override
    public boolean doHurtTarget(Entity target)
    {
        boolean bit = super.doHurtTarget(target);
        if (bit)
        {
            CreatureVoices.oneOff(this, ModSounds.BLEEDER_BITE, BITE_HEARD_FOR);
        }
        return bit;
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4.0D).add(Attributes.MOVEMENT_SPEED, 1.0D).add(Attributes.ATTACK_DAMAGE, 2.0D).add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return BleederVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalBleederModels(), this.random);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, ATTACK_SPEED, true));
        this.goalSelector.addGoal(3, new RandomSwimmingGoal(this, 1.0D, 40));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // It hunts on sight rather than waiting to be hit, which is what makes it a danger
        // rather than scenery. No line-of-sight requirement: these things come out of the murk.
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false, false));
    }
}
