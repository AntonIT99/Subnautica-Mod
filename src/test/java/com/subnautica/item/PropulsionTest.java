package com.subnautica.item;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import net.minecraft.world.phys.Vec3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PropulsionTest
{
    private static final double TOP = 0.5;
    private static final double THRUST = 0.1;

    @Test
    @DisplayName("thrust pushes along the direction the diver is looking")
    void pushesAlongTheLook()
    {
        Vec3 pushed = Propulsion.thrust(Vec3.ZERO, new Vec3(0, 0, 1), THRUST, TOP);

        assertEquals(0.0, pushed.x, 1.0E-9);
        assertEquals(0.0, pushed.y, 1.0E-9);
        assertEquals(THRUST, pushed.z, 1.0E-9);
    }

    @Test
    @DisplayName("a look vector that is not a unit vector does not thrust harder")
    void normalisesTheLook()
    {
        Vec3 pushed = Propulsion.thrust(Vec3.ZERO, new Vec3(0, 0, 40), THRUST, TOP);

        assertEquals(THRUST, pushed.length(), 1.0E-9);
    }

    @Test
    @DisplayName("momentum below the cap is kept, so letting go coasts")
    void keepsMomentum()
    {
        Vec3 pushed = Propulsion.thrust(new Vec3(0, 0, 0.2), new Vec3(0, 0, 1), THRUST, TOP);

        assertEquals(0.3, pushed.z, 1.0E-9);
    }

    @Test
    @DisplayName("the glide has a top speed rather than an acceleration")
    void capsTheTotalSpeed()
    {
        Vec3 motion = new Vec3(0, 0, 0.1);
        for (int tick = 0; tick < 200; tick++)
        {
            motion = Propulsion.thrust(motion, new Vec3(0, 0, 1), THRUST, TOP);
        }

        assertEquals(TOP, motion.length(), 1.0E-9);
    }

    @Test
    @DisplayName("the cap counts a dive as speed, so falling fast is not a free sprint")
    void countsExistingMotionTowardsTheCap()
    {
        Vec3 pushed = Propulsion.thrust(new Vec3(0, -TOP, 0), new Vec3(0, 0, 1), THRUST, TOP);

        assertEquals(TOP, pushed.length(), 1.0E-9);
        assertTrue(pushed.z < THRUST, "forward speed was not traded against the dive");
    }
}
