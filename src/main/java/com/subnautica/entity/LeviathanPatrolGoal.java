package com.subnautica.entity;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Swims a leviathan about the place it belongs to, when it has nothing to chase.
 *
 * <p>
 * Straight lines between points picked round its home, rather than paths. A path is worked out
 * for a body one box wide and a leviathan is ten of them long; and the game's own leviathans swim
 * open water in long, lazy legs, which is what a straight line to a far point looks like. A point
 * is only taken if the water between here and there is open, sampled along the way.
 */
public class LeviathanPatrolGoal extends Goal
{
    private static final int TRIES = 8;
    private static final int LONGEST_LEG = 600;
    private static final double ARRIVED = 8.0D;
    private static final double SAMPLE_EVERY = 6.0D;

    private final Leviathan leviathan;
    private final double range;
    private final double rise;
    private final double speed;
    private Vec3 goal;
    private int ticks;

    /**
     * @param range
     *            how far from home it goes, in blocks
     * @param rise
     *            how far above or below home it goes; 0 for an animal that keeps its depth
     */
    public LeviathanPatrolGoal(Leviathan leviathan, double range, double rise, double speed)
    {
        this.leviathan = leviathan;
        this.range = range;
        this.rise = rise;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse()
    {
        return this.leviathan.getTarget() == null && this.leviathan.isInWater();
    }

    @Override
    public void start()
    {
        this.goal = null;
    }

    @Override
    public void tick()
    {
        this.ticks++;
        if (this.goal == null || this.ticks > LONGEST_LEG || this.leviathan.horizontalCollision || this.leviathan.position().distanceTo(this.goal) < ARRIVED)
        {
            this.goal = pick();
            this.ticks = 0;
        }
        if (this.goal != null)
        {
            this.leviathan.getMoveControl().setWantedPosition(this.goal.x, this.goal.y, this.goal.z, this.speed);
        }
    }

    private Vec3 pick()
    {
        Vec3 home = Vec3.atCenterOf(this.leviathan.home());
        for (int attempt = 0; attempt < TRIES; attempt++)
        {
            double angle = this.leviathan.getRandom().nextDouble() * Math.PI * 2.0D;
            double distance = this.range * (0.3D + 0.7D * this.leviathan.getRandom().nextDouble());
            double height = this.rise * (this.leviathan.getRandom().nextDouble() * 2.0D - 1.0D);
            Vec3 point = home.add(Math.cos(angle) * distance, height, Math.sin(angle) * distance);
            if (isOpenTo(point))
            {
                return point;
            }
        }
        return null;
    }

    private boolean isOpenTo(Vec3 point)
    {
        Vec3 from = this.leviathan.position();
        int steps = Math.max(1, (int) (from.distanceTo(point) / SAMPLE_EVERY));
        for (int step = 1; step <= steps; step++)
        {
            if (!this.leviathan.isOpenWater(from.lerp(point, step / (double) steps)))
            {
                return false;
            }
        }
        return true;
    }
}
