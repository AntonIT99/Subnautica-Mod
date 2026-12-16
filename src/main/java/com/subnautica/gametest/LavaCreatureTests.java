package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.LavaLarva;
import com.subnautica.entity.LavaLizard;
import com.subnautica.registry.ModBlocks;
import com.subnautica.registry.ModEntities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cod;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.function.Supplier;

/**
 * The lava zone's pair: the lava lizard, whose crust gives it armour and a spit, and the larva.
 *
 * <p>
 * The lizard is five metres long and the arena nine blocks across, so each lizard here is shrunk to
 * a quarter, as {@code docs/porting-creatures.md} says to; its crust, its spit and its range do not
 * depend on its size. A cod with its AI off stands in for a diver.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LavaCreatureTests
{
    private LavaCreatureTests()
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

    private static LavaLizard lizard(GameTestHelper helper, BlockPos at)
    {
        LavaLizard lizard = helper.spawn(ModEntities.LAVA_LIZARD.get(), at);
        lizard.setSize(0.25F);
        // Still, so the spit is tested at the range it was set at rather than wherever the chase took it.
        lizard.setNoAi(true);
        return lizard;
    }

    private static Cod still(GameTestHelper helper, BlockPos at)
    {
        Cod cod = helper.spawn(EntityType.COD, at);
        cod.setNoAi(true);
        return cod;
    }

    private static boolean spat(GameTestHelper helper, LavaLizard lizard)
    {
        AABB arena = new AABB(helper.absolutePos(new BlockPos(-2, -2, -2))).minmax(new AABB(helper.absolutePos(new BlockPos(10, 12, 10))));
        return !helper.getLevel().getEntitiesOfClass(SmallFireball.class, arena, ball -> ball.getOwner() == lizard).isEmpty();
    }

    /** In its crust and with a diver some blocks off, it spits; and the crust is armour. */
    @GameTest(template = "basin", timeoutTicks = 200)
    public static void aCrustedLizardSpitsFromRange(GameTestHelper helper)
    {
        flood(helper);
        LavaLizard lizard = lizard(helper, new BlockPos(1, 3, 1));
        Cod prey = still(helper, new BlockPos(7, 3, 7));
        lizard.setTarget(prey);
        helper.assertTrue(lizard.hasCrust(), "a new lava lizard has no crust");
        helper.assertTrue(lizard.getAttributeValue(Attributes.ARMOR) >= 5.0D, "the crust gives no armour: " + lizard.getAttributeValue(Attributes.ARMOR));
        helper.succeedWhen(() -> helper.assertTrue(spat(helper, lizard), "the lizard never spat at a target eight blocks off"));
    }

    /**
     * A blow struck by hand breaks the crust: the armour goes, and so does the spit. Proven by
     * waiting longer than its longest cooldown with a target in range and seeing nothing thrown.
     */
    @GameTest(template = "basin", timeoutTicks = 260)
    public static void aBrokenCrustTakesTheArmourAndTheSpit(GameTestHelper helper)
    {
        flood(helper);
        LavaLizard lizard = lizard(helper, new BlockPos(1, 3, 1));
        Cod prey = still(helper, new BlockPos(7, 3, 7));
        lizard.hurt(helper.getLevel().damageSources().mobAttack(prey), 1.0F);
        helper.assertFalse(lizard.hasCrust(), "a blow by hand left the crust whole");
        helper.assertTrue(lizard.getAttributeValue(Attributes.ARMOR) < 1.0D, "the crust's armour stayed: " + lizard.getAttributeValue(Attributes.ARMOR));
        lizard.setTarget(prey);
        helper.onEachTick(() -> helper.assertFalse(spat(helper, lizard), "a lizard without its crust spat"));
        helper.runAtTickTime(240L, helper::succeed);
    }

    /** Against a vent's molten rock, a broken crust forms again. */
    @GameTest(template = "basin", timeoutTicks = 100)
    public static void aCrustFormsAgainAgainstMoltenRock(GameTestHelper helper)
    {
        flood(helper);
        LavaLizard lizard = lizard(helper, new BlockPos(4, 2, 4));
        lizard.hurt(helper.getLevel().damageSources().mobAttack(still(helper, new BlockPos(6, 2, 6))), 1.0F);
        helper.assertFalse(lizard.hasCrust(), "the crust did not break");
        helper.setBlock(new BlockPos(4, 1, 4), ModBlocks.MOLTEN_ROCK.get());
        helper.succeedWhen(() ->
        {
            helper.assertTrue(lizard.hasCrust(), "the crust never formed again on molten rock");
            helper.assertTrue(lizard.getAttributeValue(Attributes.ARMOR) >= 5.0D, "the crust came back without its armour");
        });
    }

    /** Neither burns, as the game has it: the larva lives in the lava zone and the lizard in lava. */
    @GameTest(template = "empty")
    public static void neitherLavaCreatureBurns(GameTestHelper helper)
    {
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.WATER);
        LavaLarva larva = helper.spawn(ModEntities.LAVA_LARVA.get(), new BlockPos(1, 1, 1));
        LavaLizard lizard = helper.spawn(ModEntities.LAVA_LIZARD.get(), new BlockPos(1, 1, 1));
        helper.assertTrue(larva.fireImmune(), "the lava larva burns");
        helper.assertTrue(lizard.fireImmune(), "the lava lizard burns");
        helper.succeed();
    }

    /** Both spawn with a variant and a box their length could fill, at any natural size. */
    @GameTest(template = "empty")
    public static void everyLavaCreatureGetsASaneBox(GameTestHelper helper)
    {
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.WATER);
        ServerLevel level = helper.getLevel();
        record Expected(Supplier<? extends EntityType<? extends Fauna>> kind, float width, float minHeight, float maxHeight)
        {}
        List<Expected> kinds = List.of(new Expected(ModEntities.LAVA_LARVA, 1.0F, 0.2F, 0.7F), new Expected(ModEntities.LAVA_LIZARD, 4.0F, 0.8F, 2.0F));
        for (Expected expected : kinds)
        {
            Fauna creature = helper.spawn(expected.kind().get(), new BlockPos(1, 1, 1));
            creature.finalizeSpawn(level, level.getCurrentDifficultyAt(creature.blockPosition()), MobSpawnType.NATURAL, null);
            String name = expected.kind().get().toShortString();
            float size = creature.size();
            helper.assertTrue(creature.variant() != null, name + " spawned without a variant");
            helper.assertTrue(Math.abs(creature.getBbWidth() - expected.width() * size) < 0.01F, name + " has a box " + creature.getBbWidth() + " wide at size " + size);
            helper.assertTrue(creature.getBbHeight() >= expected.minHeight() && creature.getBbHeight() <= expected.maxHeight(), name + " has a box " + creature.getBbHeight() + " tall");
        }
        helper.succeed();
    }
}
