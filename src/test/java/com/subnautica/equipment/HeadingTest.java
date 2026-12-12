package com.subnautica.equipment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeadingTest
{
    @Test
    @DisplayName("Minecraft's yaw of zero faces south, so the compass reads 180 there")
    void convertsYawToBearing()
    {
        assertEquals(180.0F, Heading.fromYaw(0.0F), 1.0E-4);
        assertEquals(0.0F, Heading.fromYaw(180.0F), 1.0E-4, "yaw 180 is north");
        assertEquals(90.0F, Heading.fromYaw(-90.0F), 1.0E-4, "yaw -90 is east");
        assertEquals(270.0F, Heading.fromYaw(90.0F), 1.0E-4, "yaw 90 is west");
    }

    @Test
    @DisplayName("a yaw that has wound round many turns still reads as one bearing")
    void wrapsAccumulatedYaw()
    {
        // A player who spins keeps accumulating yaw; Minecraft never normalises it for us.
        assertEquals(Heading.fromYaw(45.0F), Heading.fromYaw(45.0F + 720.0F), 1.0E-3);
        assertEquals(Heading.fromYaw(45.0F), Heading.fromYaw(45.0F - 1080.0F), 1.0E-3);
    }

    @Test
    @DisplayName("the bearing is never negative, so the number under the tape reads 0 to 359")
    void staysInACircle()
    {
        for (float yaw = -1000.0F; yaw <= 1000.0F; yaw += 7.5F)
        {
            float heading = Heading.fromYaw(yaw);
            assertTrue(heading >= 0.0F && heading < 360.0F, "bearing out of range for yaw " + yaw + ": " + heading);
        }
    }

    @Test
    @DisplayName("the lettered points sit where a compass puts them")
    void lettersThePoints()
    {
        assertEquals("N", Heading.pointAt(0));
        assertEquals("E", Heading.pointAt(90));
        assertEquals("S", Heading.pointAt(180));
        assertEquals("W", Heading.pointAt(270));
        assertEquals("NE", Heading.pointAt(45));
    }

    @Test
    @DisplayName("the tape walks past zero in both directions, so negative points still have letters")
    void lettersPointsBelowZero()
    {
        // The arc either side of a diver facing north runs through -45 and -90.
        assertEquals("NW", Heading.pointAt(-45));
        assertEquals("W", Heading.pointAt(-90));
        assertEquals("N", Heading.pointAt(360));
    }

    @Test
    @DisplayName("only every third tick is lettered, and the rest are plain marks")
    void tellsPointsFromTicks()
    {
        assertTrue(Heading.isPoint(0));
        assertTrue(Heading.isPoint(-45));
        assertFalse(Heading.isPoint(15));
        assertFalse(Heading.isPoint(-30));
    }
}
