package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * Half a metre of slow, round fish, and the one a diver will eventually drink.
 *
 * <p>
 * Deliberately the easiest thing in the water to catch: it lets you get within four blocks and
 * leaves slowly when it does go. In Subnautica it is the fish you filter for water, so a
 * bladderfish that darted off like a peeper would make the thing you need most the thing hardest
 * to get. The drinking itself waits for P10, which owns food and items.
 */
public class Bladderfish extends PreyFish
{
    public Bladderfish(EntityType<? extends Bladderfish> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return preyAttributes(3.0D, 0.7D);
    }

    @Override
    protected float fleeDistance()
    {
        return 4.0F;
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
        return 20;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return BladderfishVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalBladderfishModels(), this.random);
    }
}
