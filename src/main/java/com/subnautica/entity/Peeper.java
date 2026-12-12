package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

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

    public Peeper(EntityType<? extends Peeper> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 3.0D).add(Attributes.MOVEMENT_SPEED, 1.0D);
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return PeeperVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalPeeperModels(), this.random);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, FLEE_DISTANCE, FLEE_SPEED, FLEE_SPEED_FAR));
        this.goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0D, 10));
    }
}
