package com.subnautica.item;

import net.minecraft.world.phys.Vec3;

/**
 * The arithmetic of being pushed through water, kept apart from the item that does the pushing.
 *
 * <p>
 * Separate because this is the part worth testing and the only part that can be tested without a
 * player: a thrust that accelerates forever, or that lets a diver swim backwards at full speed, is a
 * bug in these four lines and not in the event plumbing around them.
 */
public final class Propulsion
{
    private Propulsion()
    {}

    /**
     * Adds thrust along {@code look} without letting the result exceed {@code topSpeed}.
     *
     * <p>
     * The cap is on the whole motion rather than on the part we add, so a diver already falling
     * fast is not handed a free sprint, and the glide has a speed instead of an acceleration.
     * Momentum below the cap is kept: letting go should coast, not stop.
     */
    public static Vec3 thrust(Vec3 motion, Vec3 look, double thrust, double topSpeed)
    {
        Vec3 pushed = motion.add(look.normalize().scale(thrust));
        double speed = pushed.length();
        return speed > topSpeed ? pushed.scale(topSpeed / speed) : pushed;
    }
}
