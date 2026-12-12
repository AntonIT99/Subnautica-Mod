package com.subnautica.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * A fish that gets out of the way.
 *
 * <p>
 * Pulled out of the peeper when the shallows got four more species at once, because the pattern
 * was already written five times over: a little health, a flee distance, a random swim. What each
 * species still decides for itself is the only thing worth writing per species - how far it lets
 * a diver come, how fast it leaves, and how far it wanders between stops.
 *
 * <p>
 * Not every quiet creature is one of these. The cuddlefish comes <em>towards</em> a diver and the
 * rockgrub barely moves, so neither extends this; a base that had to express those too would be a
 * base that expresses nothing.
 */
public abstract class PreyFish extends Fauna
{
    protected PreyFish(EntityType<? extends PreyFish> type, Level level)
    {
        super(type, level);
    }

    /** Health and speed for a fish of this size; species that want more say so. */
    public static AttributeSupplier.Builder preyAttributes(double health, double speed)
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, speed);
    }

    /** How close a diver gets before it leaves, in blocks. */
    protected abstract float fleeDistance();

    /** How fast it leaves: near, then once it has some water between them. */
    protected abstract double fleeSpeed();

    protected abstract double fleeSpeedFar();

    /** How far it wanders between stops; a fish that hovers wants a small number. */
    protected abstract int wanderInterval();

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, fleeDistance(), fleeSpeed(), fleeSpeedFar()));
        this.goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0D, wanderInterval()));
    }
}
