package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.entity.Biter;
import com.subnautica.entity.Blighter;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.Skirmisher;
import com.subnautica.registry.ModEntities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Cod;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.function.Supplier;

/**
 * The biter and the blighter: a hunter that bites and leaves, and a biter pack that hunts as one.
 *
 * <p>
 * None of these needs a player, which is what makes them testable at all - a target can be handed
 * over directly and a cod bitten as well as a diver. The one rule that does key on a player, how
 * far each species sees, is a distance check and is left to the client.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SkirmisherTests
{
    private SkirmisherTests()
    {}

    private static void flood(GameTestHelper helper)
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

    /**
     * One of a pack finds something, and the whole pack has it - but not a pack of another kind.
     *
     * <p>
     * Checked on the same tick, before any goal has run, so it is the handover being measured and
     * not three hunters each happening to notice the same cod.
     */
    @GameTest(template = "basin")
    public static void aPackSharesItsQuarry(GameTestHelper helper)
    {
        flood(helper);
        Biter first = helper.spawn(ModEntities.BITER.get(), new BlockPos(2, 4, 2));
        Biter second = helper.spawn(ModEntities.BITER.get(), new BlockPos(6, 4, 2));
        Biter third = helper.spawn(ModEntities.BITER.get(), new BlockPos(6, 4, 6));
        Blighter stranger = helper.spawn(ModEntities.BLIGHTER.get(), new BlockPos(2, 4, 6));
        Cod prey = helper.spawn(EntityType.COD, new BlockPos(4, 4, 4));

        first.setTarget(prey);

        helper.assertTrue(second.getTarget() == prey, "the second biter did not join the hunt");
        helper.assertTrue(third.getTarget() == prey, "the third biter did not join the hunt");
        helper.assertTrue(stranger.getTarget() == null, "a blighter joined a biter pack's hunt");
        helper.succeed();
    }

    /**
     * A blighter hunts alone: a second one beside it is not handed its quarry.
     *
     * <p>
     * It was first built as a pack hunter like the biter, which is what the donors' shared model
     * suggested and what the game says it is not. This holds the correction.
     */
    @GameTest(template = "basin")
    public static void aBlighterHuntsAlone(GameTestHelper helper)
    {
        flood(helper);
        Blighter first = helper.spawn(ModEntities.BLIGHTER.get(), new BlockPos(2, 4, 2));
        Blighter second = helper.spawn(ModEntities.BLIGHTER.get(), new BlockPos(4, 4, 2));
        Cod prey = helper.spawn(EntityType.COD, new BlockPos(4, 4, 4));

        first.setTarget(prey);

        helper.assertTrue(first.getTarget() == prey, "the blighter would not take a target at all");
        helper.assertTrue(second.getTarget() == null, "a blighter passed its quarry on as if it hunted in packs");
        helper.succeed();
    }

    /**
     * A bite is followed by a break: it swims off, and the prey is not bitten again while it does.
     *
     * <p>
     * This is the whole of what keeps a pack fair - without it four biters on a diver are four
     * bites a second - so it is held here rather than trusted to the numbers.
     */
    @GameTest(template = "basin", timeoutTicks = 300)
    public static void aBiteIsFollowedByABreak(GameTestHelper helper)
    {
        flood(helper);
        Biter biter = helper.spawn(ModEntities.BITER.get(), new BlockPos(3, 4, 4));
        Cod prey = helper.spawn(EntityType.COD, new BlockPos(4, 4, 4));
        // Enough health to survive two bites, so a second bite shows as damage rather than death.
        prey.setHealth(prey.getMaxHealth());
        float full = prey.getHealth();
        float[] afterFirst = new float[1];
        biter.setTarget(prey);

        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(prey.getHealth() < full, "the biter never bit")).thenExecute(() ->
        {
            afterFirst[0] = prey.getHealth();
            helper.assertTrue(biter.isRetreating(), "it bit and did not break off");
        }).thenExecuteFor(30, () ->
        {
            helper.assertTrue(biter.isRetreating(), "the break ended inside thirty ticks");
            helper.assertTrue(prey.getHealth() >= afterFirst[0], "it bit again while it was meant to be swimming clear");
        }).thenSucceed();
    }

    /**
     * Something that hurts it sends it off for longer than its own bite does.
     *
     * <p>
     * Read at a hundred ticks: past the 40 a bite earns and inside the 160 a wound does, so the
     * test fails if the two were ever swapped or the wound forgotten.
     */
    @GameTest(template = "basin", timeoutTicks = 200)
    public static void aWoundDrivesItOffForLonger(GameTestHelper helper)
    {
        flood(helper);
        Blighter blighter = helper.spawn(ModEntities.BLIGHTER.get(), new BlockPos(4, 4, 4));
        Cod attacker = helper.spawn(EntityType.COD, new BlockPos(2, 4, 4));
        ServerLevel level = helper.getLevel();
        helper.assertFalse(blighter.isRetreating(), "it was retreating before anything happened");

        blighter.hurt(level.damageSources().mobAttack(attacker), 1.0F);
        helper.assertTrue(blighter.isRetreating(), "it was hurt and stayed where it was");

        helper.runAtTickTime(100L, () ->
        {
            helper.assertTrue(blighter.isAlive(), "the blighter died of a one-point wound");
            helper.assertTrue(blighter.isRetreating(), "a wound sent it off for no longer than a bite does");
            helper.succeed();
        });
    }

    /** Both species spawn with a variant and a box a fish a metre and a half long could fill, at any natural size. */
    @GameTest(template = "empty")
    public static void everySkirmisherGetsASaneBox(GameTestHelper helper)
    {
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.WATER);
        ServerLevel level = helper.getLevel();
        List<Supplier<? extends EntityType<? extends Skirmisher>>> kinds = List.of(ModEntities.BITER, ModEntities.BLIGHTER);
        for (Supplier<? extends EntityType<? extends Skirmisher>> kind : kinds)
        {
            Fauna fish = helper.spawn(kind.get(), new BlockPos(1, 1, 1));
            fish.finalizeSpawn(level, level.getCurrentDifficultyAt(fish.blockPosition()), MobSpawnType.NATURAL, null);
            String name = kind.get().toShortString();
            helper.assertTrue(fish.variant() != null, name + " spawned without a variant");
            helper.assertTrue(fish.getBbWidth() >= 1.0F && fish.getBbWidth() <= 2.0F, name + " has a box " + fish.getBbWidth() + " wide");
            helper.assertTrue(fish.getBbHeight() >= 0.4F && fish.getBbHeight() <= 1.3F, name + " has a box " + fish.getBbHeight() + " tall");
        }
        helper.succeed();
    }
}
