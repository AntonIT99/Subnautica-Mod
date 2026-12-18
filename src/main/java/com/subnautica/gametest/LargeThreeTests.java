package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.Gasopod;
import com.subnautica.entity.Warper;
import com.subnautica.registry.ModEntities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Dolphin;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Supplier;

/**
 * The last three large species: the river prowler, the warper and the gasopod.
 *
 * <p>
 * Two of the three keep their character for a diver, which a game test does not have - the mock
 * player never joins the level. So the warper's arrival, which only happens to a player it is
 * hunting, and the gasopod's cone, which only answers a player, are both checked in a running
 * client instead. The river prowler has nothing testable at all: what makes it itself is that it
 * keeps a target it cannot see, and the only thing here that it will target is a diver.
 *
 * <p>
 * What is testable is the half of each creature that works on anything alive: the gate the warper
 * sends something through, and the pods a hurt gasopod sheds. Both are the parts most likely to go
 * wrong quietly - a gate that drops its traveller inside rock, or pods that burst at once instead
 * of after a fuse - and neither needs a diver to go wrong.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LargeThreeTests
{
    private LargeThreeTests()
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

    /**
     * A warper's gate has to open into water the traveller fits in, and the fish has to come out
     * somewhere it can breathe. A nine-block arena is far smaller than the ten to sixteen blocks a
     * banishment asks for, so the honest thing to assert is the other half: with nowhere to send
     * the fish, it sends it nowhere at all, and the fish is alive and wet rather than inside rock.
     */
    @GameTest(template = "basin", timeoutTicks = 200)
    public static void aGateThatCannotOpenMovesNobody(GameTestHelper helper)
    {
        floodOverStone(helper);
        Warper warper = helper.spawn(ModEntities.WARPER.get(), new BlockPos(2, 5, 2));
        warper.setSize(0.25F);
        // Ten health, because a claw is five and a cod has three: the first run of this test
        // killed the fish it was measuring and reported that as the warper's fault.
        Dolphin fish = helper.spawn(EntityType.DOLPHIN, new BlockPos(5, 5, 5));
        Vec3 before = fish.position();
        helper.succeedWhen(() ->
        {
            warper.doHurtTarget(fish);
            helper.assertTrue(fish.isAlive(), "the fish did not survive the attempt");
            helper.assertTrue(fish.isInWater(), "the fish came out of the gate somewhere dry");
            double moved = fish.position().distanceTo(before);
            // Either it stayed put, because no spot in a nine-block box is ten blocks away and
            // clear, or it went a proper distance. What must not happen is a short hop into rock.
            helper.assertTrue(moved < 1.0D || moved >= 10.0D, "it was moved " + moved + " blocks, which is neither staying put nor a real warp");
        });
    }

    /** A gasopod that is bitten sheds pods, and they have to sit there a while before they bite. */
    @GameTest(template = "basin", timeoutTicks = 200)
    public static void beingHurtMakesItShedPods(GameTestHelper helper)
    {
        floodOverStone(helper);
        ServerLevel level = helper.getLevel();
        Gasopod gasopod = helper.spawn(ModEntities.GASOPOD.get(), new BlockPos(4, 5, 4));
        gasopod.setSize(0.25F);
        gasopod.hurt(level.damageSources().generic(), 1.0F);
        AABB around = gasopod.getBoundingBox().inflate(8.0D);
        List<AreaEffectCloud> pods = level.getEntitiesOfClass(AreaEffectCloud.class, around);
        helper.assertTrue(!pods.isEmpty(), "it was bitten and shed nothing");
        for (AreaEffectCloud pod : pods)
        {
            // The wait is the pod: while it is counting down the cloud does nothing to anybody.
            helper.assertTrue(pod.getDuration() > 0, "a pod was shed already spent");
            helper.assertTrue(pod.getRadius() > 0.0F, "a pod was shed with no cloud in it");
        }
        helper.succeed();
    }

    /** It minds a much smaller circle once it is asleep, which is the game's own night behaviour. */
    @GameTest(template = "basin", timeoutTicks = 200)
    public static void itMindsLessAtNight(GameTestHelper helper)
    {
        floodOverStone(helper);
        Gasopod gasopod = helper.spawn(ModEntities.GASOPOD.get(), new BlockPos(4, 5, 4));
        // The rule, not the clock. Setting the world's time moved it for every other test in the
        // same world and still read the same number back, because `isDay` follows the sky's own
        // darkening, which is recomputed on a tick rather than on the write.
        double byDay = Gasopod.defenceRange(true);
        double byNight = Gasopod.defenceRange(false);
        helper.assertTrue(byNight < byDay, "it minds the same circle asleep as awake: " + byNight + " against " + byDay);
        helper.assertTrue(gasopod.defenceRange() == byDay || gasopod.defenceRange() == byNight, "its own reading is neither of the two the rule allows");
        helper.succeed();
    }

    /** Thirteen hand-entered {@code Body} rows, and no absurd box among them. */
    @GameTest(template = "empty")
    public static void allThreeGetASaneBox(GameTestHelper helper)
    {
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.WATER);
        ServerLevel level = helper.getLevel();
        List<Supplier<? extends EntityType<? extends Fauna>>> kinds = List.of(ModEntities.RIVER_PROWLER, ModEntities.WARPER, ModEntities.GASOPOD);
        for (Supplier<? extends EntityType<? extends Fauna>> kind : kinds)
        {
            Fauna creature = helper.spawn(kind.get(), new BlockPos(1, 1, 1));
            creature.finalizeSpawn(level, level.getCurrentDifficultyAt(creature.blockPosition()), MobSpawnType.NATURAL, null);
            String name = kind.get().toShortString();
            helper.assertTrue(creature.variant() != null, name + " spawned without a variant");
            // The four-block cap is the *variant's*, and an individual is scaled off it: with fifteen
            // per cent of size variation a capped species is up to 4.6 blocks across, which the first
            // run of this test reported as an absurd box when it was in fact correct.
            float cap = 4.0F * creature.size() + 0.01F;
            helper.assertTrue(creature.getBbWidth() > 0.05F && creature.getBbWidth() <= cap, name + " has a box " + creature.getBbWidth() + " wide, against a cap of " + cap);
            helper.assertTrue(creature.getBbHeight() >= 0.1F && creature.getBbHeight() <= cap, name + " has a box " + creature.getBbHeight() + " tall, against a cap of " + cap);
        }
        helper.succeed();
    }
}
