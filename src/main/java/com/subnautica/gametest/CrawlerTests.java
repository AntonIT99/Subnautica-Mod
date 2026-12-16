package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.entity.BloodCrawler;
import com.subnautica.entity.CaveCrawler;
import com.subnautica.entity.Crawler;
import com.subnautica.entity.Fauna;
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
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Supplier;

/**
 * The crawlers: creatures that walk the seabed, climb what is in their way, and live on land as
 * well as in the sea.
 *
 * <p>
 * Each test is about a way a walker differs from the swimmers before it, because those are the
 * things a {@code Fauna} gets wrong by default: it drowns in air, paths through open water, and
 * would happily hang mid-sea. A cod with its AI off stands in for a diver wherever a target is
 * needed, since a mock player cannot be targeted.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrawlerTests
{
    private CrawlerTests()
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

    private static Cod still(GameTestHelper helper, BlockPos at)
    {
        Cod cod = helper.spawn(EntityType.COD, at);
        cod.setNoAi(true);
        return cod;
    }

    /** Let go in open water, it goes down and stands on the floor rather than swimming. */
    @GameTest(template = "basin", timeoutTicks = 100)
    public static void aCrawlerSinksToTheFloor(GameTestHelper helper)
    {
        flood(helper);
        CaveCrawler crawler = helper.spawn(ModEntities.CAVE_CRAWLER.get(), new BlockPos(4, 7, 4));
        double floor = helper.absoluteVec(new Vec3(0, 2, 0)).y;
        helper.succeedWhen(() ->
        {
            helper.assertTrue(crawler.onGround(), "the crawler has not reached the floor");
            helper.assertTrue(crawler.getY() < floor + 0.5D, "the crawler stands at " + crawler.getY() + ", not on the floor at " + floor);
        });
    }

    /** It goes after what it hunts along the floor, not up through the water as a fish would. */
    @GameTest(template = "basin", timeoutTicks = 200)
    public static void aCrawlerWalksTheFloorToItsQuarry(GameTestHelper helper)
    {
        flood(helper);
        BloodCrawler crawler = helper.spawn(ModEntities.BLOOD_CRAWLER.get(), new BlockPos(2, 2, 2));
        Cod prey = still(helper, new BlockPos(6, 2, 6));
        crawler.setTarget(prey);
        float start = prey.getHealth();
        double ceiling = helper.absoluteVec(new Vec3(0, 3.5, 0)).y;
        helper.onEachTick(() -> helper.assertTrue(crawler.getY() < ceiling, "the crawler left the floor for open water, at " + crawler.getY()));
        helper.succeedWhen(() -> helper.assertTrue(prey.getHealth() < start || !prey.isAlive(), "the crawler never reached its quarry"));
    }

    /** Something on top of a pillar it cannot path up is reached by climbing the pillar's side. */
    @GameTest(template = "basin", timeoutTicks = 200)
    public static void aCrawlerClimbsToWhatItCannotWalkTo(GameTestHelper helper)
    {
        flood(helper);
        for (int y = 2; y <= 4; y++)
        {
            helper.setBlock(new BlockPos(5, y, 4), Blocks.STONE);
        }
        CaveCrawler crawler = helper.spawn(ModEntities.CAVE_CRAWLER.get(), new BlockPos(3, 2, 4));
        Cod prey = still(helper, new BlockPos(5, 5, 4));
        crawler.setTarget(prey);
        double top = helper.absoluteVec(new Vec3(0, 4.5, 0)).y;
        helper.succeedWhen(() -> helper.assertTrue(crawler.getY() > top, "the crawler stayed at " + crawler.getY() + " below the pillar's top"));
    }

    /** Left on dry land for longer than a fish's air lasts, it takes no harm: it breathes air too. */
    @GameTest(template = "basin", timeoutTicks = 400)
    public static void aCrawlerDoesNotDrownInAir(GameTestHelper helper)
    {
        for (int x = 1; x <= 7; x++)
        {
            for (int z = 1; z <= 7; z++)
            {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
        CaveCrawler crawler = helper.spawn(ModEntities.CAVE_CRAWLER.get(), new BlockPos(4, 2, 4));
        crawler.setNoAi(true);
        float health = crawler.getHealth();
        // Kept for the failure message: the game forgets a damage source forty ticks after it.
        String[] hurt = {"nothing"};
        helper.onEachTick(() ->
        {
            if (crawler.getLastDamageSource() != null && "nothing".equals(hurt[0]))
            {
                hurt[0] = crawler.getLastDamageSource().getMsgId() + " at tick " + crawler.tickCount;
            }
        });
        // A water animal's 300 ticks of air, and the twenty more before the first lost breath hurts.
        helper.runAtTickTime(340L, () ->
        {
            helper.assertTrue(crawler.getHealth() >= health, "the crawler lost health in air, " + health + " to " + crawler.getHealth() + ", last hurt by " + hurt[0]);
            helper.assertTrue(crawler.getAirSupply() == crawler.getMaxAirSupply(), "the crawler's air ran down to " + crawler.getAirSupply());
            helper.succeed();
        });
    }

    /** The game makes the cave crawler immune to fire, which is how it lives aboard the burning Aurora; the blood crawler is not. */
    @GameTest(template = "empty")
    public static void onlyTheCaveCrawlerTakesNoFire(GameTestHelper helper)
    {
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.WATER);
        CaveCrawler cave = helper.spawn(ModEntities.CAVE_CRAWLER.get(), new BlockPos(1, 1, 1));
        BloodCrawler blood = helper.spawn(ModEntities.BLOOD_CRAWLER.get(), new BlockPos(1, 1, 1));
        helper.assertTrue(cave.fireImmune(), "the cave crawler burns");
        helper.assertFalse(blood.fireImmune(), "the blood crawler was made fire-immune, which the game does not say of it");
        helper.succeed();
    }

    /**
     * Natural spawns put a crawler only where it stands on something: on the floor of the sea,
     * never in the open water above it, and never in air.
     */
    @GameTest(template = "basin")
    public static void aCrawlerSpawnsOnlyOnTheFloor(GameTestHelper helper)
    {
        flood(helper);
        ServerLevel level = helper.getLevel();
        EntityType<CaveCrawler> type = ModEntities.CAVE_CRAWLER.get();
        helper.assertTrue(Crawler.canSpawnOnFloor(type, level, MobSpawnType.SPAWNER, helper.absolutePos(new BlockPos(4, 2, 4)), level.random), "a crawler may not spawn on the seabed");
        helper.assertFalse(Crawler.canSpawnOnFloor(type, level, MobSpawnType.SPAWNER, helper.absolutePos(new BlockPos(4, 5, 4)), level.random), "a crawler may spawn in open water");
        helper.assertFalse(Crawler.canSpawnOnFloor(type, level, MobSpawnType.SPAWNER, helper.absolutePos(new BlockPos(4, 10, 4)), level.random), "a crawler may spawn in air");
        helper.succeed();
    }

    /** Both species spawn with a variant and a box their length and their legs could fill, at any natural size. */
    @GameTest(template = "empty")
    public static void everyCrawlerGetsASaneBox(GameTestHelper helper)
    {
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.WATER);
        ServerLevel level = helper.getLevel();
        record Expected(Supplier<? extends EntityType<? extends Crawler>> kind, float width, float minHeight, float maxHeight)
        {}
        List<Expected> kinds = List.of(new Expected(ModEntities.CAVE_CRAWLER, 1.0F, 0.2F, 1.2F), new Expected(ModEntities.BLOOD_CRAWLER, 2.0F, 0.8F, 3.7F));
        for (Expected expected : kinds)
        {
            Fauna crawler = helper.spawn(expected.kind().get(), new BlockPos(1, 1, 1));
            crawler.finalizeSpawn(level, level.getCurrentDifficultyAt(crawler.blockPosition()), MobSpawnType.NATURAL, null);
            String name = expected.kind().get().toShortString();
            float size = crawler.size();
            helper.assertTrue(crawler.variant() != null, name + " spawned without a variant");
            helper.assertTrue(Math.abs(crawler.getBbWidth() - expected.width() * size) < 0.01F, name + " has a box " + crawler.getBbWidth() + " wide at size " + size);
            helper.assertTrue(crawler.getBbHeight() >= expected.minHeight() && crawler.getBbHeight() <= expected.maxHeight(), name + " has a box " + crawler.getBbHeight() + " tall");
        }
        helper.succeed();
    }
}
