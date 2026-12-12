package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.entity.Sandshark;
import com.subnautica.registry.ModEntities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cod;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ambush, which is the whole creature.
 *
 * <p>
 * A sand shark that quietly stopped burying would still swim, still bite, and still look right;
 * nothing on screen would say the one thing that makes it different from the stalker had gone.
 * The same holds for the two halves of the rule it hides by - that it only comes up for something
 * close, and that it will not bury in ground it could not dig.
 *
 * <p>
 * None of this needs a player, which is why it is testable at all: a target can be handed over
 * directly, and the game test server's mock player would never have worked.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SandsharkTests
{
    /** Longer than the two hundred ticks it waits, with room for the swim down. */
    private static final long SETTLED = 320L;

    private SandsharkTests()
    {}

    /** A flooded box on a floor of the given stuff, and a shark small enough to swim in it. */
    private static Sandshark overFloorOf(GameTestHelper helper, BlockState floor)
    {
        for (int x = 1; x <= 7; x++)
        {
            for (int z = 1; z <= 7; z++)
            {
                helper.setBlock(new BlockPos(x, 1, z), floor);
                for (int y = 2; y <= 5; y++)
                {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }
        Sandshark shark = helper.spawn(ModEntities.SANDSHARK.get(), new BlockPos(4, 4, 4));
        // Four and a half metres of shark will not manoeuvre in a nine-block box.
        shark.setSize(0.25F);
        return shark;
    }

    /** Left alone over sand, it settles into it. */
    @GameTest(template = "basin", timeoutTicks = 420)
    public static void itBuriesItselfWhenNothingIsAbout(GameTestHelper helper)
    {
        Sandshark shark = overFloorOf(helper, Blocks.SAND.defaultBlockState());
        helper.runAtTickTime(SETTLED, () ->
        {
            helper.assertTrue(shark.isAlive(), "the shark died before it could bury");
            helper.assertTrue(shark.isBuried(), "it was left alone over sand and never buried");
            helper.succeed();
        });
    }

    /** Over stone there is nothing to get into, so it stays in the open. */
    @GameTest(template = "basin", timeoutTicks = 420)
    public static void itWillNotBuryInStone(GameTestHelper helper)
    {
        Sandshark shark = overFloorOf(helper, Blocks.STONE.defaultBlockState());
        helper.runAtTickTime(SETTLED, () ->
        {
            helper.assertTrue(shark.isAlive(), "the shark died before the check");
            helper.assertFalse(shark.isBuried(), "it buried itself in solid stone");
            helper.succeed();
        });
    }

    /** Something swimming over it brings it up. */
    @GameTest(template = "basin", timeoutTicks = 480)
    public static void itComesUpForSomethingClose(GameTestHelper helper)
    {
        Sandshark shark = overFloorOf(helper, Blocks.SAND.defaultBlockState());
        helper.runAtTickTime(SETTLED, () ->
        {
            helper.assertTrue(shark.isBuried(), "it never buried, so there is no ambush to test");
            Cod prey = helper.spawn(EntityType.COD, new BlockPos(4, 3, 4));
            shark.setTarget(prey);
        });
        helper.runAtTickTime(SETTLED + 20L, () ->
        {
            helper.assertFalse(shark.isBuried(), "something swam right over it and it stayed down");
            helper.succeed();
        });
    }

    /** Being hit brings it out wherever the blow came from, or cover would beat a bow. */
    @GameTest(template = "basin", timeoutTicks = 480)
    public static void beingHitBringsItOut(GameTestHelper helper)
    {
        Sandshark shark = overFloorOf(helper, Blocks.SAND.defaultBlockState());
        helper.runAtTickTime(SETTLED, () ->
        {
            helper.assertTrue(shark.isBuried(), "it never buried, so there is nothing to shoot at");
            shark.hurt(shark.damageSources().generic(), 1.0F);
            helper.assertFalse(shark.isBuried(), "it was hit and stayed in the sand");
            helper.succeed();
        });
    }

    /** Something at the far end of its range does not, or the hiding would be decoration. */
    @GameTest(template = "basin", timeoutTicks = 480)
    public static void itStaysDownForSomethingFarOff(GameTestHelper helper)
    {
        Sandshark shark = overFloorOf(helper, Blocks.SAND.defaultBlockState());
        helper.runAtTickTime(SETTLED, () ->
        {
            helper.assertTrue(shark.isBuried(), "it never buried, so there is no ambush to test");
            // Within its twenty-four block follow range, well outside the six it strikes from.
            Cod prey = helper.spawn(EntityType.COD, new BlockPos(4, 20, 4));
            shark.setTarget(prey);
        });
        helper.runAtTickTime(SETTLED + 20L, () ->
        {
            helper.assertTrue(shark.isBuried(), "it came up for something sixteen blocks away");
            helper.succeed();
        });
    }
}
