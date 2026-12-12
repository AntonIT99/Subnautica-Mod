package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.Rockgrub;
import com.subnautica.registry.ModEntities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.function.Supplier;

/**
 * The four quiet species the shallows got at once.
 *
 * <p>
 * Only one of them has behaviour a test can see. The cuddlefish's whole character is that it
 * swims over to a diver, and a game test has no diver to be swum to - the mock player never joins
 * the level, which cost the mesmer's lure its test too. That one is checked in a running client
 * instead. What is testable is the rockgrub keeping to the floor, and that fifteen hand-entered
 * {@code Body} rows did not put an absurd box on anything.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class QuietFishTests
{
    private QuietFishTests()
    {}

    private static void floodOverStone(GameTestHelper helper)
    {
        for (int x = 1; x <= 7; x++)
        {
            for (int z = 1; z <= 7; z++)
            {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                for (int y = 2; y <= 8; y++)
                {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }
    }

    /** A grub that drifted up the water column would be a grub in name only. */
    @GameTest(template = "basin", timeoutTicks = 300)
    public static void theRockgrubKeepsToTheFloor(GameTestHelper helper)
    {
        floodOverStone(helper);
        Rockgrub grub = helper.spawn(ModEntities.ROCKGRUB.get(), new BlockPos(4, 8, 4));
        double started = grub.getY();
        helper.runAtTickTime(200L, () ->
        {
            helper.assertTrue(grub.isAlive(), "the grub died before it could settle");
            double above = grub.heightAboveGround();
            helper.assertTrue(above >= 0.0D, "it lost the ground entirely, at y " + grub.getY());
            helper.assertTrue(grub.getY() < started - 1.0D, "it was dropped at " + started + " and is still at " + grub.getY() + ", " + above + " above the floor");
            // Not just lower: close to the rock. Measured here rather than in a client, where
            // reading a grub's position by teleporting the diver onto it shoves it back up and
            // settles it into a tidy, entirely false equilibrium two blocks off the floor.
            helper.assertTrue(above <= 1.0D, "it settled " + above + " blocks above the rock, which is hovering, not clinging");
            helper.succeed();
        });
    }

    /**
     * Every one of the four spawns with a variant and a box a creature could plausibly fill.
     *
     * <p>
     * Fifteen {@code Body} rows were measured and typed in by hand. A transposed pair of numbers
     * would not fail anything - it would just put a two-block box on a twenty-centimetre grub, or
     * a box too small to click on a fish - so the bounds are checked rather than the values.
     */
    @GameTest(template = "empty")
    public static void allFourGetASaneBox(GameTestHelper helper)
    {
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.WATER);
        ServerLevel level = helper.getLevel();
        List<Supplier<? extends EntityType<? extends Fauna>>> kinds = List.of(ModEntities.BLADDERFISH, ModEntities.HOVERFISH, ModEntities.ROCKGRUB, ModEntities.CUDDLEFISH);
        for (Supplier<? extends EntityType<? extends Fauna>> kind : kinds)
        {
            Fauna fish = helper.spawn(kind.get(), new BlockPos(1, 1, 1));
            fish.finalizeSpawn(level, level.getCurrentDifficultyAt(fish.blockPosition()), MobSpawnType.NATURAL, null);
            String name = kind.get().toShortString();
            helper.assertTrue(fish.variant() != null, name + " spawned without a variant");
            helper.assertTrue(fish.getBbWidth() > 0.05F && fish.getBbWidth() <= 4.0F, name + " has a box " + fish.getBbWidth() + " wide");
            helper.assertTrue(fish.getBbHeight() >= 0.1F && fish.getBbHeight() <= 4.0F, name + " has a box " + fish.getBbHeight() + " tall");
        }
        helper.succeed();
    }
}
