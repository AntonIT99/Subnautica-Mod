package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * The quick one of the reef.
 *
 * <p>
 * The reginald lives in deeper water than the shallows fish and is the hardest of the small fish
 * to catch up with: it notices a diver at seven blocks and leaves faster than anything else that
 * flees. Where the peeper is the fish you catch without trying, this is the one you have to mean.
 */
public class Reginald extends PreyFish
{
    public Reginald(EntityType<? extends Reginald> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return preyAttributes(5.0D, 0.9D);
    }

    @Override
    protected float fleeDistance()
    {
        return 7.0F;
    }

    @Override
    protected double fleeSpeed()
    {
        return 1.6D;
    }

    @Override
    protected double fleeSpeedFar()
    {
        return 1.3D;
    }

    @Override
    protected int wanderInterval()
    {
        return 30;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return ReginaldVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalReginaldModels(), this.random);
    }
}
