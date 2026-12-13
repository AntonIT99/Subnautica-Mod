package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * The one that comes in shoals.
 *
 * <p>
 * In Subnautica a boomerang is rarely alone, and a shoal is the thing about it a diver would
 * notice before its shape. So it keeps with its own kind through {@link ShoalGoal}, the first
 * creature here that pays any attention to another of its species, and otherwise behaves like
 * the peeper it shares the shallows with: quick to leave, never far.
 */
public class Boomerang extends PreyFish
{
    /** Further than the spawn group spreads, so a group that spawned together stays together. */
    private static final double SHOAL_RANGE = 10.0D;
    private static final double SHOAL_SPACING = 2.0D;

    public Boomerang(EntityType<? extends Boomerang> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return preyAttributes(3.0D, 0.8D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        // Below fleeing and above wandering: a diver scatters the shoal, and it regathers after.
        this.goalSelector.addGoal(3, new ShoalGoal(this, SHOAL_RANGE, SHOAL_SPACING, 1.1D));
    }

    @Override
    protected float fleeDistance()
    {
        return 6.0F;
    }

    @Override
    protected double fleeSpeed()
    {
        return 1.4D;
    }

    @Override
    protected double fleeSpeedFar()
    {
        return 1.1D;
    }

    @Override
    protected int wanderInterval()
    {
        return 40;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return BoomerangVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalBoomerangModels(), this.random);
    }
}
