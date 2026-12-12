package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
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
 * The kelp forest's predator, and the first creature here that is a real fight.
 *
 * <p>
 * The peeper flees, the bleeder nips, the crashfish spends itself in one blow. A stalker simply
 * hunts, and keeps hunting: it is fast, it has teeth, and it does not stop at one bite.
 *
 * <p>
 * The donors agree that it hits for four and disagree about how much it can take -
 * {@code subnautica_flow} gives it 50 health and {@code se} 120. Fifty is taken. A hundred and
 * twenty against a diver with a knife is not a fight, it is a wall, and the point of the kelp
 * forest is that it can be swum through by someone who is careful.
 *
 * <p>
 * What is not built is the salvage. A stalker in Subnautica collects metal, carries it about and
 * drops a tooth when it loses one on something hard - which is how a player gets the tooth they
 * need. That is an item behaviour and waits for P10, where the items are.
 */
public class Stalker extends Fauna
{
    public Stalker(EntityType<? extends Stalker> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 50.0D).add(Attributes.MOVEMENT_SPEED, 1.0D).add(Attributes.ATTACK_DAMAGE, 4.0D).add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return StalkerVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalStalkerModels(), this.random);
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
}
