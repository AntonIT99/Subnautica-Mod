package com.subnautica.entity;

import net.minecraft.world.entity.ai.goal.Goal;

import java.util.Comparator;
import java.util.EnumSet;

/**
 * Keeps a Sea Treader with the others, because the game's walk in herds.
 *
 * <p>
 * "The Sea Treader travels in herds, frequently emitting loud, echoing calls", and those herds
 * "follow predetermined paths" through the Sea Treader's Path, its cave system and the edge of
 * the Grand Reef. The paths are not in the data this mod reads and so are not built; the herd is,
 * and it is the half a diver actually sees. A treader that has wandered away from company closes
 * the gap and then goes back to grazing.
 *
 * <p>
 * Each follows the nearest treader with a lower id than its own, which sounds arbitrary and is
 * the point: the rule is a total order, so there is always exactly one animal that follows nobody
 * and the rest close on it, directly or through each other. Two treaders each walking towards the
 * other is how a herd ends up oscillating on the spot, and an order is the cheapest way to never
 * have that. Which one leads does not matter; that one of them does is what makes it a herd
 * rather than a crowd.
 */
public class SeaTreaderHerdGoal extends Goal
{
    /** How far it looks for company, in blocks. */
    private static final double SIGHT = 48.0D;
    /** Further apart than this and it goes to close the gap. */
    private static final double APART = 16.0D;
    /** Once this near it has arrived, and grazes again. */
    private static final double CLOSE = 8.0D;
    /** How often it asks the navigator again, in ticks: the one it follows is walking too. */
    private static final int RETHINK = 40;

    private final SeaTreaderLeviathan treader;
    private final double speed;
    private SeaTreaderLeviathan company;
    private int ticks;

    public SeaTreaderHerdGoal(SeaTreaderLeviathan treader, double speed)
    {
        this.treader = treader;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse()
    {
        this.company = aheadOfIt();
        return this.company != null && this.treader.distanceTo(this.company) > APART;
    }

    @Override
    public boolean canContinueToUse()
    {
        return this.company != null && this.company.isAlive() && this.treader.distanceTo(this.company) > CLOSE;
    }

    @Override
    public void start()
    {
        this.ticks = 0;
    }

    @Override
    public void stop()
    {
        this.company = null;
        this.treader.getNavigation().stop();
    }

    @Override
    public void tick()
    {
        this.treader.getLookControl().setLookAt(this.company, 10.0F, 10.0F);
        if (--this.ticks <= 0)
        {
            this.ticks = RETHINK;
            this.treader.getNavigation().moveTo(this.company, this.speed);
        }
    }

    /** The nearest treader it defers to, or nothing if it is the one at the head. */
    private SeaTreaderLeviathan aheadOfIt()
    {
        return this.treader.level()
            .getEntitiesOfClass(SeaTreaderLeviathan.class, this.treader.getBoundingBox().inflate(SIGHT), other -> other != this.treader && other.isAlive() && other.getId() < this.treader.getId())
            .stream().min(Comparator.comparingDouble(this.treader::distanceToSqr)).orElse(null);
    }
}
