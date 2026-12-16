package com.subnautica.gametest;

import com.subnautica.Subnautica;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * What can be said about the ocean dimension from here, which is less than it looks.
 *
 * <p>
 * The dimension itself cannot be checked in a game test. {@code minecraft:dimension} is read from
 * the datapack when a <em>world</em> is created, and the game test server builds its world from a
 * fixed set of dimensions, so neither the level nor the level stem registry ever contains ours.
 * Measured, not assumed: both lookups came back empty against a world deleted first.
 *
 * <p>
 * The dimension is therefore checked in a running client by {@code scripts/crater-check.py}, which
 * travels into it and reads back depth, biome and sea level. What belongs here is the half that
 * needs no dimension of ours at all: that adding one changed nothing about the Overworld.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OceanTests
{
    private OceanTests()
    {}

    @GameTest(template = "empty")
    public static void theOverworldIsLeftAlone(GameTestHelper helper)
    {
        // The whole point of a dimension of our own: nothing above changes shape because of it.
        helper.assertValueEqual(helper.getLevel().dimensionType().minY(), -64, "the Overworld's floor");
        helper.assertValueEqual(helper.getLevel().dimensionType().height(), 384, "the Overworld's height");

        helper.succeed();
    }
}
