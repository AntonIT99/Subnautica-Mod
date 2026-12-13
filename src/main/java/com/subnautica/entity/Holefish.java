package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * The big, slow one.
 *
 * <p>
 * At eighty centimetres it is the largest of the small fish and the sturdiest, and it moves like
 * it: it lets a diver closer than anything but the bladderfish and does not hurry when it goes.
 * Subnautica's holefish is a food fish of the shallows, and the slowest one there to catch would
 * make a poor first meal.
 */
public class Holefish extends PreyFish
{
    public Holefish(EntityType<? extends Holefish> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return preyAttributes(6.0D, 0.6D);
    }

    @Override
    protected float fleeDistance()
    {
        return 5.0F;
    }

    @Override
    protected double fleeSpeed()
    {
        return 1.1D;
    }

    @Override
    protected double fleeSpeedFar()
    {
        return 0.9D;
    }

    @Override
    protected int wanderInterval()
    {
        // Long, unhurried crossings.
        return 80;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return HolefishVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalHolefishModels(), this.random);
    }
}
