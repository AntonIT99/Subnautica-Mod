package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.entity.Crabsnake;
import com.subnautica.registry.ModEntities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The two things that make a crabsnake different from everything else here: it goes home, and it
 * knows when to stop.
 *
 * <p>
 * Both are testable where the mesmer's lure was not, because neither needs a player - a den is a
 * position and morale is arithmetic on damage taken. That is worth the two tests: a crabsnake
 * that quietly stopped going home would be an ordinary wandering predator, and nothing about the
 * way it looks or fights would say so.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrabsnakeTests
{
    private CrabsnakeTests()
    {}

    private static void flood(GameTestHelper helper)
    {
        for (int x = 1; x <= 7; x++)
        {
            for (int y = 1; y <= 4; y++)
            {
                for (int z = 1; z <= 7; z++)
                {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }
    }

    /** Carried off from its den, it works its way back. */
    @GameTest(template = "basin", timeoutTicks = 400)
    public static void itFindsItsWayHome(GameTestHelper helper)
    {
        flood(helper);
        Crabsnake snake = helper.spawn(ModEntities.CRABSNAKE.get(), new BlockPos(2, 2, 2));
        // Twenty-five metres of animal will not swim about in a nine-block box. Shrunk to the
        // smallest the mod draws, which also exercises the size machinery: a den and a change of
        // heart are the same whatever size the creature is.
        snake.setSize(0.25F);
        helper.runAtTickTime(5L, () ->
        {
            Vec3 den = snake.den();
            helper.assertTrue(den != null, "it never settled on a den");
            // Dropped across the arena, with nothing to fight, so only the way home is left.
            snake.setPos(helper.absoluteVec(new Vec3(6.5D, 2.5D, 6.5D)));
            double startedAt = snake.position().distanceTo(den);
            helper.runAtTickTime(200L, () ->
            {
                double now = snake.position().distanceTo(den);
                helper.assertTrue(now < startedAt - 1.0D, "it stayed where it was put instead of going home: " + startedAt + " -> " + now);
                helper.succeed();
            });
        });
    }

    /** Hurt enough in one fight and it breaks off, which is how a diver gets past one. */
    @GameTest(template = "basin", timeoutTicks = 200)
    public static void enoughDamageMakesItBreakOff(GameTestHelper helper)
    {
        flood(helper);
        Crabsnake snake = helper.spawn(ModEntities.CRABSNAKE.get(), new BlockPos(2, 2, 2));
        // Twenty-five metres of animal will not swim about in a nine-block box. Shrunk to the
        // smallest the mod draws, which also exercises the size machinery: a den and a change of
        // heart are the same whatever size the creature is.
        snake.setSize(0.25F);
        helper.runAtTickTime(5L, () ->
        {
            helper.assertTrue(!snake.isSulking(), "it was sulking before anything touched it");
            // Spread over several blows, because the count is of a fight and not of one hit.
            for (int blow = 0; blow < 4; blow++)
            {
                snake.hurt(helper.getLevel().damageSources().generic(), 9.0F);
                snake.invulnerableTime = 0;
            }
            helper.assertTrue(snake.isSulking(), "thirty-six damage did not make it break off");
            helper.succeed();
        });
    }
}
