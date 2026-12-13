package com.subnautica.entity;

import net.minecraft.world.entity.ai.goal.Goal;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Keeps a fish with others of its kind.
 *
 * <p>
 * Vanilla has this already, as {@code FollowFlockLeaderGoal}, but it is typed to
 * {@code AbstractSchoolingFish} and {@code Fauna} cannot be one: the base it would have to give up
 * is the one carrying every species' variants, sizes and spawn rule. So this is the same idea
 * written against {@code Fauna}.
 *
 * <p>
 * The leader is the fish with the lowest entity id among those in range, which every member
 * works out the same way without telling each other anything. A rule where each fish follows
 * its nearest neighbour would be simpler and is wrong: two fish closest to each other chase one
 * another, and the shoal splits into pairs. The leader itself does not use this goal; it
 * wanders, and the rest come along.
 */
public final class ShoalGoal extends Goal
{
    /** How often a member looks round for its leader, in ticks; searching every tick is waste. */
    private static final int LOOK_INTERVAL = 20;

    private final Fauna fish;
    private final double range;
    private final double spacing;
    private final double speed;

    @Nullable
    private Fauna leader;
    private int untilLook;
    private int untilRepath;

    /**
     * @param range
     *            how far off another of its kind still counts as the same shoal, in blocks
     * @param spacing
     *            how close it keeps to the leader before it stops swimming after it
     * @param speed
     *            how fast it catches up, as a multiple of its movement speed
     */
    public ShoalGoal(Fauna fish, double range, double spacing, double speed)
    {
        this.fish = fish;
        this.range = range;
        this.spacing = spacing;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse()
    {
        if (this.untilLook-- > 0)
        {
            return false;
        }
        this.untilLook = LOOK_INTERVAL;
        this.leader = findLeader();
        return this.leader != null && this.fish.distanceToSqr(this.leader) > this.spacing * this.spacing;
    }

    @Override
    public boolean canContinueToUse()
    {
        return this.leader != null && this.leader.isAlive() && this.fish.distanceToSqr(this.leader) <= this.range * this.range && this.fish.distanceToSqr(this.leader) > this.spacing * this.spacing;
    }

    @Override
    public void start()
    {
        this.untilRepath = 0;
    }

    @Override
    public void stop()
    {
        this.leader = null;
        this.fish.getNavigation().stop();
    }

    @Override
    public void tick()
    {
        if (this.leader != null && this.untilRepath-- <= 0)
        {
            this.untilRepath = adjustedTickDelay(10);
            // Through the navigation, not the move control: a Fauna steered directly in water
            // barely moves, which the crabsnake found the slow way.
            this.fish.getNavigation().moveTo(this.leader, this.speed);
        }
    }

    /** The shoal's leader as this fish sees it, or null when it is the leader or alone. */
    @Nullable
    Fauna findLeader()
    {
        List<? extends Fauna> kin = this.fish.level().getEntitiesOfClass(this.fish.getClass(), this.fish.getBoundingBox().inflate(this.range), Fauna::isAlive);
        Fauna first = kin.stream().min(Comparator.comparingInt(Fauna::getId)).orElse(null);
        return first == null || first == this.fish ? null : first;
    }
}
