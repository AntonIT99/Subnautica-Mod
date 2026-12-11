package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.pda.Knowledge;
import com.subnautica.pda.ScanEntries;
import com.subnautica.pda.ScanEntry;
import com.subnautica.pda.ScanProgress;
import com.subnautica.registry.ModBlocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;

/**
 * That the databank is really made of data.
 *
 * <p>
 * The point of this file is the directory: a custom datapack registry loads from
 * {@code data/&lt;pack&gt;/&lt;registry namespace&gt;/&lt;registry path&gt;/}, which is one path
 * segment longer than it looks and silently yields an empty registry when it is wrong. A mod whose
 * PDA knows nothing would otherwise look like a scanner bug.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DatabankTests
{
    private DatabankTests()
    {}

    @GameTest(template = "empty")
    public static void theDatabankIsLoadedFromData(GameTestHelper helper)
    {
        helper.assertValueEqual(ScanEntries.entries(helper.getLevel()).size(), 5, "scan entries loaded from data");

        ScanEntry outcrop = ScanEntries.forBlock(helper.getLevel(), ModBlocks.LIMESTONE_OUTCROP.get().defaultBlockState()).orElseThrow().value();
        helper.assertValueEqual(outcrop.scans(), 1, "scans needed for a limestone outcrop");
        helper.assertFalse(outcrop.isFragment(), "an outcrop was treated as a fragment");

        ScanEntry fabricator = ScanEntries.forBlock(helper.getLevel(), ModBlocks.FABRICATOR.get().defaultBlockState()).orElseThrow().value();
        helper.assertTrue(fabricator.isFragment(), "the fabricator entry is not a fragment");
        helper.assertValueEqual(fabricator.unlocks().orElseThrow().toString(), "subnautica:power_cell", "the blueprint the fabricator entry unlocks");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nothingIsLockedUntilADimensionOptsIn(GameTestHelper helper)
    {
        // The test world is an ordinary dimension, where no feature is opted in, so a recipe an
        // entry does claim is still free here. This is the sandbox setting answering for real.
        ResourceLocation gated = ResourceLocation.fromNamespaceAndPath("subnautica", "power_cell");
        helper.assertFalse(Knowledge.isBlueprintLocked(ScanProgress.EMPTY, helper.getLevel(), gated), "a gate closed in a dimension that never opted in");

        // And a recipe no entry claims is never gated anywhere, which is what keeps gating opt-in
        // from the data side rather than a thing every new recipe has to be excused from.
        ResourceLocation ungated = ResourceLocation.fromNamespaceAndPath("subnautica", "copper_wire");
        helper.assertFalse(Knowledge.isBlueprintLocked(ScanProgress.EMPTY, helper.getLevel(), ungated), "an unclaimed recipe was gated");

        helper.succeed();
    }
}
