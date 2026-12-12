package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * The shallows' commonest fish, and the first creature of the phase: harmless, edible later, and
 * the thing a player sees before anything else in the water.
 */
public class Peeper extends PreyFish
{
    /** How close a player gets before it bolts, and how much faster it swims while fleeing. */
    private static final float FLEE_DISTANCE = 8.0F;
    private static final double FLEE_SPEED = 1.6D;
    private static final double FLEE_SPEED_FAR = 1.2D;

    /** How far it wanders between stops: the longest of the quiet fish, which is why it is seen. */
    private static final int WANDER = 10;

    public Peeper(EntityType<? extends Peeper> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return preyAttributes(3.0D, 1.0D);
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
    protected float fleeDistance()
    {
        return FLEE_DISTANCE;
    }

    @Override
    protected double fleeSpeed()
    {
        return FLEE_SPEED;
    }

    @Override
    protected double fleeSpeedFar()
    {
        return FLEE_SPEED_FAR;
    }

    @Override
    protected int wanderInterval()
    {
        return WANDER;
    }
}
