package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * The one that holds its place.
 *
 * <p>
 * Its name is the behaviour: it hangs in the water on six legs a side rather than cruising, so it
 * wanders in short hops and goes back to standing still. Against the peeper's ten-block runs that
 * reads as a different animal even before you look at it, which is the point of giving four
 * species of quiet fish four different numbers.
 */
public class Hoverfish extends PreyFish
{
    public Hoverfish(EntityType<? extends Hoverfish> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return preyAttributes(4.0D, 0.6D);
    }

    @Override
    protected float fleeDistance()
    {
        return 6.0F;
    }

    @Override
    protected double fleeSpeed()
    {
        return 1.3D;
    }

    @Override
    protected double fleeSpeedFar()
    {
        return 1.0D;
    }

    @Override
    protected int wanderInterval()
    {
        // Short hops rather than crossings: this is the fish that hovers.
        return 60;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return HoverfishVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalHoverfishModels(), this.random);
    }
}
