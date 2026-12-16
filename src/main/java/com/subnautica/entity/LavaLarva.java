package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.level.Level;

/**
 * The parasite of the lava zone, which feeds on electrical energy.
 *
 * <p>
 * What makes it dangerous in the game is that it latches onto a vehicle and drains its power cells,
 * and there are no vehicles yet, so that waits for them, as the bleeder's latch waits for a drain of
 * its own. Until then it is what the game shows of it with nothing to feed on: it swims aimlessly,
 * keeps away from what might hurt it, and screeches and flees when something does.
 *
 * <p>
 * The game gives it a hundred health, a third of the stalker's; {@code subnautica_flow}'s fifteen
 * keeps that proportion against this mod's stalker of fifty. Heat does not hurt it.
 */
public class LavaLarva extends PreyFish
{
    private static final double PANIC_SPEED = 1.6D;

    public LavaLarva(EntityType<? extends LavaLarva> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return preyAttributes(15.0D, 0.7D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        // Above keeping away: a larva that has been hit leaves at once, whoever did it.
        this.goalSelector.addGoal(0, new PanicGoal(this, PANIC_SPEED));
    }

    @Override
    protected float fleeDistance()
    {
        return 5.0F;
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

    /** Long, since the game has it drifting rather than going anywhere. */
    @Override
    protected int wanderInterval()
    {
        return 60;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return LavaLarvaVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalLavaLarvaModels(), this.random);
    }
}
