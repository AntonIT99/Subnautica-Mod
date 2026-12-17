package com.subnautica.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * How a hunting leviathan takes something: round it, at it, away from it.
 *
 * <p>
 * The game's Reaper "seems to circle its prey for some time before attacking and often strikes
 * from behind", and its Ghost "will spiral up and charge", bite, "and swim some distance away, as
 * if losing interest". Those are one shape with different numbers: a while spent circling at a
 * distance, a charge that ends in a bite or in giving up, and a withdrawal. The species gives the
 * numbers and says what a bite does.
 */
public class LeviathanHuntGoal extends Goal
{
    private static final double TURN_PER_TICK = 0.025D;
    private static final int LONGEST_CHARGE = 200;
    private static final double WITHDRAW_TO = 48.0D;

    private final Leviathan leviathan;
    private final int circleTicks;
    private final double circleRadius;
    private final double chargeSpeed;
    private final int withdrawTicks;
    private Phase phase = Phase.CIRCLE;
    private int ticks;
    private double angle;

    private enum Phase
    {
        CIRCLE, CHARGE, WITHDRAW
    }

    public LeviathanHuntGoal(Leviathan leviathan, int circleTicks, double circleRadius, double chargeSpeed, int withdrawTicks)
    {
        this.leviathan = leviathan;
        this.circleTicks = circleTicks;
        this.circleRadius = circleRadius;
        this.chargeSpeed = chargeSpeed;
        this.withdrawTicks = withdrawTicks;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse()
    {
        LivingEntity target = this.leviathan.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public void start()
    {
        LivingEntity target = this.leviathan.getTarget();
        this.phase = Phase.CIRCLE;
        this.ticks = 0;
        this.angle = target == null ? 0.0D : Math.atan2(this.leviathan.getZ() - target.getZ(), this.leviathan.getX() - target.getX());
    }

    @Override
    public boolean requiresUpdateEveryTick()
    {
        return true;
    }

    @Override
    public void tick()
    {
        LivingEntity target = this.leviathan.getTarget();
        if (target == null)
        {
            return;
        }
        this.ticks++;
        switch (this.phase)
        {
            case CIRCLE -> circle(target);
            case CHARGE -> charge(target);
            case WITHDRAW -> withdraw(target);
        }
    }

    private void circle(LivingEntity target)
    {
        this.angle += TURN_PER_TICK;
        Vec3 round = target.position().add(Math.cos(this.angle) * this.circleRadius, 0.0D, Math.sin(this.angle) * this.circleRadius);
        this.leviathan.getMoveControl().setWantedPosition(round.x, round.y, round.z, 1.0D);
        if (this.ticks >= this.circleTicks)
        {
            enter(Phase.CHARGE);
            this.leviathan.onCharge(target);
        }
    }

    private void charge(LivingEntity target)
    {
        Vec3 at = target.getEyePosition();
        this.leviathan.getMoveControl().setWantedPosition(at.x, at.y, at.z, this.chargeSpeed);
        this.leviathan.getLookControl().setLookAt(target);
        if (this.leviathan.reaches(target))
        {
            this.leviathan.strike(target);
            enter(Phase.WITHDRAW);
        }
        else if (this.ticks > LONGEST_CHARGE)
        {
            enter(Phase.CIRCLE);
        }
    }

    private void withdraw(LivingEntity target)
    {
        Vec3 away = this.leviathan.position().subtract(target.position());
        Vec3 to = this.leviathan.position().add((away.lengthSqr() < 1.0E-4D ? this.leviathan.heading() : away.normalize()).scale(WITHDRAW_TO));
        this.leviathan.getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.0D);
        if (this.ticks >= this.withdrawTicks)
        {
            enter(Phase.CIRCLE);
            this.leviathan.onWithdrawn();
        }
    }

    private void enter(Phase next)
    {
        this.phase = next;
        this.ticks = 0;
    }
}
