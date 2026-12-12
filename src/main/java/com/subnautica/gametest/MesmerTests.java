package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.entity.Mesmer;
import com.subnautica.registry.ModEntities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The rule the mesmer's hold turns on, and the state it starts in.
 *
 * <p>
 * The hold itself is not tested here, and cannot be: it needs a player who is in the level and
 * in the water, and {@code GameTestHelper#makeMockPlayer} builds a {@code Player} it never adds
 * to the level. Such a player is in no player list and never ticks, so it is invisible to the
 * search and never wet. The lure is checked against a real player in the bridged client instead;
 * what is held here is the arithmetic that decides whether a diver is still looking.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MesmerTests
{
    private MesmerTests()
    {}

    /** Facing it, half-turned, and facing away: the three cases the hold distinguishes. */
    @GameTest(template = "empty")
    public static void lookingAwayIsWhatBreaksTheHold(GameTestHelper helper)
    {
        Vec3 towards = new Vec3(0.0D, 0.0D, -1.0D);
        helper.assertTrue(Mesmer.isFacing(new Vec3(0.0D, 0.0D, -1.0D), towards), "looking straight at it did not count as facing it");
        helper.assertTrue(Mesmer.isFacing(new Vec3(0.6D, 0.0D, -0.8D), towards), "a glance from the side should still hold");
        helper.assertTrue(!Mesmer.isFacing(new Vec3(1.0D, 0.0D, 0.0D), towards), "turning side-on should break the hold");
        helper.assertTrue(!Mesmer.isFacing(new Vec3(0.0D, 0.0D, 1.0D), towards), "turning your back should break the hold");
        helper.succeed();
    }

    /** With nobody about, it holds nobody - and in particular does not hold itself. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void aloneItHoldsNobody(GameTestHelper helper)
    {
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.WATER);
        Mesmer mesmer = helper.spawn(ModEntities.MESMER.get(), new BlockPos(1, 1, 1));
        helper.runAtTickTime(40L, () ->
        {
            helper.assertTrue(!mesmer.isHolding(), "a mesmer with no diver near it took hold of something");
            helper.succeed();
        });
    }
}
