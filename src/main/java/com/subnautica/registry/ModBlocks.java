package com.subnautica.registry;

import com.subnautica.Subnautica;
import com.subnautica.block.FabricatorBlock;
import com.subnautica.block.OutcropBlock;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Block registry. The three outcrops are the whole of P3's placed content: what a diver finds on
 * the seafloor and breaks for materials. Which material each one yields lives in its loot table,
 * in {@code data/subnautica/loot_table/blocks}, not here — the rock is the same block whatever the
 * dimension decides it should contain.
 */
public final class ModBlocks
{
    public static final DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(Subnautica.MOD_ID);

    /** Titanium and copper: the first two materials a diver meets, and the ones P4 needs first. */
    public static final DeferredBlock<OutcropBlock> LIMESTONE_OUTCROP = REGISTER.register("limestone_outcrop", () -> new OutcropBlock(MapColor.SAND));

    /** Lead, silver and gold: the middle tier, for tools and electronics. */
    public static final DeferredBlock<OutcropBlock> SANDSTONE_OUTCROP = REGISTER.register("sandstone_outcrop", () -> new OutcropBlock(MapColor.TERRACOTTA_ORANGE));

    /** Diamond, lithium and gold: the deep tier, worth the dive that reaches it. */
    public static final DeferredBlock<OutcropBlock> SHALE_OUTCROP = REGISTER.register("shale_outcrop", () -> new OutcropBlock(MapColor.DEEPSLATE));

    /**
     * The fabricator. Harder than a rock and quiet about it: a machine a diver carries to a base
     * and sets down, not something to break by hand on the way past.
     */
    public static final DeferredBlock<FabricatorBlock> FABRICATOR = REGISTER.register("fabricator",
        () -> new FabricatorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5F).sound(SoundType.METAL).requiresCorrectToolForDrops()));

    private ModBlocks()
    {}
}
