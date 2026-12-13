package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The one that watches you.
 *
 * <p>
 * An eyeye is mostly eye, so the thing it does is turn it on a diver: from eight blocks it keeps
 * looking at whoever is near while it drifts. It only leaves when they are within three - closer
 * than any other fish allows - because an animal whose behaviour is to look has to let itself be
 * looked at.
 *
 * <p>
 * The watching cannot be game-tested, for the reason the mesmer's lure and the cuddlefish's
 * approach could not: a mock player never joins the level, so there is nobody to look at.
 */
public class Eyeye extends PreyFish
{
    private static final float WATCH_RANGE = 8.0F;

    public Eyeye(EntityType<? extends Eyeye> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return preyAttributes(3.0D, 0.6D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        // A probability of one: LookAtPlayerGoal is built to glance now and then, and this fish
        // does not glance.
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, WATCH_RANGE, 1.0F));
    }

    @Override
    protected float fleeDistance()
    {
        return 3.0F;
    }

    @Override
    protected double fleeSpeed()
    {
        return 1.2D;
    }

    @Override
    protected double fleeSpeedFar()
    {
        return 1.0D;
    }

    @Override
    protected int wanderInterval()
    {
        return 50;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return EyeyeVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalEyeyeModels(), this.random);
    }
}
