package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.FaunaVariant;
import com.subnautica.registry.ModEntities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Blocks;

/**
 * That a creature's size reaches both the things it has to reach.
 *
 * <p>
 * Size is one number with two jobs: the renderer draws by it and the box is built from it. They
 * are set in different places, so they can drift apart, and the failure is quiet - a creature
 * drawn twice the size of what you can hit looks like bad aim rather than a bug. The box is what
 * a test can see, so that is what is checked here.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SizeTests
{
    /** What the default config allows either way. */
    private static final float SPREAD = 0.15F;
    private static final float TOLERANCE = 0.02F;

    private SizeTests()
    {}

    /**
     * A peeper spawned the way the world spawns one.
     *
     * <p>
     * {@code GameTestHelper#spawn} does not call {@code finalizeSpawn} - the class does not
     * mention it anywhere - and that is where a size is rolled, so a test that only spawns is
     * quietly measuring a creature that was never finished. Natural spawns, spawn eggs and
     * {@code /summon} all call it; this does too.
     */
    private static Fauna spawnPeeper(GameTestHelper helper)
    {
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.WATER);
        Fauna peeper = helper.spawn(ModEntities.PEEPER.get(), new BlockPos(1, 1, 1));
        ServerLevel level = helper.getLevel();
        peeper.finalizeSpawn(level, level.getCurrentDifficultyAt(peeper.blockPosition()), MobSpawnType.NATURAL, null);
        return peeper;
    }

    /** A spawned creature is near its ordinary size, and never absurdly far from it. */
    @GameTest(template = "empty")
    public static void aSpawnedCreatureIsNearOrdinarySize(GameTestHelper helper)
    {
        Fauna peeper = spawnPeeper(helper);
        float size = peeper.size();
        helper.assertTrue(size >= 1.0F - SPREAD - TOLERANCE && size <= 1.0F + SPREAD + TOLERANCE, "a peeper spawned at " + size + " of its ordinary size, outside what the config allows");
        helper.succeed();
    }

    /** The box is the variant's, taken at this individual's size. */
    @GameTest(template = "empty")
    public static void theBoxFollowsTheDrawnAnimal(GameTestHelper helper)
    {
        Fauna peeper = spawnPeeper(helper);
        FaunaVariant variant = peeper.variant();
        helper.assertTrue(variant != null, "a peeper spawned without a variant");

        float expectedWidth = variant.hitboxWidth() * peeper.size();
        helper.assertTrue(Math.abs(peeper.getBbWidth() - expectedWidth) < 0.01F, "its box is " + peeper.getBbWidth() + " wide where its variant at this size wants " + expectedWidth);

        // And it follows a change, which is what the renderer relies on.
        peeper.setSize(2.0F);
        helper.assertTrue(Math.abs(peeper.getBbWidth() - variant.hitboxWidth() * 2.0F) < 0.01F, "doubling the size did not double the box: " + peeper.getBbWidth());
        helper.succeed();
    }

    /**
     * Individuals actually differ.
     *
     * <p>
     * Worth its own test, because every other test here passes just as well if the roll always
     * returns one. Twelve peepers landing on exactly the same size would be a one-in-an-enormous
     * number coincidence with the spread on, and the certain outcome with it broken.
     */
    @GameTest(template = "empty")
    public static void individualsAreNotAllTheSame(GameTestHelper helper)
    {
        float first = 0.0F;
        boolean differs = false;
        for (int i = 0; i < 12; i++)
        {
            Fauna peeper = spawnPeeper(helper);
            if (i == 0)
            {
                first = peeper.size();
            }
            else if (Math.abs(peeper.size() - first) > 0.001F)
            {
                differs = true;
            }
        }
        helper.assertTrue(differs, "twelve peepers all spawned at exactly " + first + ": nothing is being rolled");
        helper.succeed();
    }

    /** However the config is set, nothing is drawn or boxed beyond what the mod will allow. */
    @GameTest(template = "empty")
    public static void sizeIsHeldWithinBounds(GameTestHelper helper)
    {
        Fauna peeper = spawnPeeper(helper);
        peeper.setSize(99.0F);
        helper.assertTrue(peeper.size() <= 4.0F, "a size of 99 was accepted: " + peeper.size());
        peeper.setSize(0.0001F);
        helper.assertTrue(peeper.size() >= 0.25F, "a size of nearly nothing was accepted: " + peeper.size());
        helper.succeed();
    }
}
