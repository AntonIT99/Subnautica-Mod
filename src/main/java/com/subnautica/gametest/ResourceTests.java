package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.registry.ModBlocks;
import com.subnautica.registry.ModItems;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The gathering model, checked where it actually happens: a rock broken in a world, and what lands
 * on the floor afterwards.
 *
 * <p>
 * Loot tables are data, and data is exactly what a unit test cannot reach — a typo in a table's
 * path or an item id leaves the code compiling, the block breaking, and nothing dropping. So this
 * breaks each outcrop many times rather than once: one break proves the block is wired to a table,
 * and many prove the table is the one meant, since a weighted roll that only ever yields its first
 * entry is a table that lost its others.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ResourceTests
{
    /**
     * Breaks per rock. Large enough that a two-entry table showing one material throughout is a
     * signal and not luck, and small enough to stay inside a game test's tick budget.
     */
    private static final int BREAKS = 24;

    private ResourceTests()
    {}

    @GameTest(template = "empty")
    public static void outcropsYieldTheirMaterials(GameTestHelper helper)
    {
        gather(helper, ModBlocks.LIMESTONE_OUTCROP.get(), "limestone", Set.of(ModItems.TITANIUM.get(), ModItems.COPPER_ORE.get()));
        gather(helper, ModBlocks.SANDSTONE_OUTCROP.get(), "sandstone", Set.of(ModItems.LEAD.get(), ModItems.SILVER_ORE.get(), ModItems.GOLD.get()));
        gather(helper, ModBlocks.SHALE_OUTCROP.get(), "shale", Set.of(ModItems.DIAMOND.get(), ModItems.LITHIUM.get(), ModItems.GOLD.get()));

        helper.succeed();
    }

    private static void gather(GameTestHelper helper, Block outcrop, String rock, Set<Item> expected)
    {
        BlockPos position = new BlockPos(1, 1, 1);
        Set<Item> seen = new HashSet<>();

        for (int attempt = 0; attempt < BREAKS; attempt++)
        {
            helper.setBlock(position, outcrop);
            // Not helper.destroyBlock: that one passes dropBlock=false and removes the block
            // without its loot, which is exactly what this test is about. Going through the level
            // with dropping on is the breaking a player does.
            helper.getLevel().destroyBlock(helper.absolutePos(position), true);
        }

        List<ItemEntity> dropped = helper.findEntities(EntityType.ITEM, 1, 1, 1, 8.0);
        helper.assertTrue(!dropped.isEmpty(), rock + " dropped nothing at all");
        for (ItemEntity entity : dropped)
        {
            Item item = entity.getItem().getItem();
            helper.assertTrue(expected.contains(item), rock + " dropped " + item + ", which is not in its loot table");
            seen.add(item);
            // Clear the floor, so the next rock is judged on its own drops.
            entity.discard();
        }

        helper.assertTrue(seen.size() >= 2, rock + " only ever dropped " + seen + " in " + BREAKS + " breaks; its table has " + expected.size() + " entries");
    }
}
