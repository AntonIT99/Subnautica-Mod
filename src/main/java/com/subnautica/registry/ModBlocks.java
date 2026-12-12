package com.subnautica.registry;

import com.subnautica.Subnautica;
import com.subnautica.block.FabricatorBlock;
import com.subnautica.block.LitFlareBlock;
import com.subnautica.block.OutcropBlock;
import com.subnautica.block.PrecursorGatewayBlock;
import com.subnautica.block.SeaPlantBlock;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Block registry. The three outcrops are the whole of P3's placed content: what a diver finds on
 * the seafloor and breaks for materials. Which material each one yields lives in its loot table,
 * in {@code data/subnautica/loot_table/blocks}, not here — the rock is the same block whatever the
 * dimension decides it should contain.
 */
public final class ModBlocks
{
    public static final DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(Subnautica.MOD_ID);

    /**
     * The gateway's frame: inert on its own, and the only block the shape check accepts.
     *
     * <p>
     * Deliberately plain stone-grade: it is built in quantity, so it has to break at a sensible
     * speed, and it is the first thing in this mod a player can make without ever having dived.
     */
    public static final DeferredBlock<Block> PRECURSOR_GATEWAY_FRAME = REGISTER.register("precursor_gateway_frame",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).requiresCorrectToolForDrops().strength(3.0F, 9.0F).sound(SoundType.COPPER)));

    /** The lit opening. It has no item: like a nether portal, it is made, not placed. */
    public static final DeferredBlock<PrecursorGatewayBlock> PRECURSOR_GATEWAY = REGISTER.register("precursor_gateway", PrecursorGatewayBlock::new);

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

    /**
     * The flora. Heights here are the block's own shape, not how tall a growth gets — that is the
     * feature's business, and a kelp bed is several of these stacked.
     */
    public static final DeferredBlock<SeaPlantBlock> RIBBON_WEED = REGISTER.register("ribbon_weed",
        () -> new SeaPlantBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).sound(SoundType.WET_GRASS).pushReaction(PushReaction.DESTROY), 14.0));
    public static final DeferredBlock<SeaPlantBlock> KELP_FROND = REGISTER.register("kelp_frond",
        () -> new SeaPlantBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).sound(SoundType.WET_GRASS).pushReaction(PushReaction.DESTROY), 16.0));

    /**
     * The one that earns its keep in the deep. P2 makes the water dark with depth on purpose, so
     * below the reef the only thing to see by is what grows there.
     */
    public static final DeferredBlock<SeaPlantBlock> GLOW_BULB = REGISTER.register("glow_bulb",
        () -> new SeaPlantBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).sound(SoundType.WET_GRASS).pushReaction(PushReaction.DESTROY).lightLevel(state -> 11), 12.0));

    /**
     * The lava zone's floor and the rock its vents are built of. A surface rule in the ocean's
     * noise settings lays it wherever that biome is, so the deep looks burnt rather than sandy
     * before a single feature has run.
     */
    public static final DeferredBlock<Block> VOLCANIC_ROCK = REGISTER.register("volcanic_rock",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.8F, 9.0F).sound(SoundType.BASALT).requiresCorrectToolForDrops()));

    /**
     * What shows through the cracks of a vent, and the brightest thing in the ocean. It is rock and
     * not a fluid on purpose: Minecraft turns lava that touches water into obsidian, so the only
     * glow that can stand in the open down here is a glow that is not lava. The lava itself is
     * sealed under the vent, where the game will keep it.
     */
    public static final DeferredBlock<Block> MOLTEN_ROCK = REGISTER.register("molten_rock",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.0F, 9.0F).sound(SoundType.BASALT).requiresCorrectToolForDrops().lightLevel(state -> 13)));

    /**
     * A flare burning where a diver planted it. Bright, breakable by hand, and gone in five
     * minutes; {@link LitFlareBlock} explains why the mod's portable light is a block you put down
     * rather than one you carry.
     */
    public static final DeferredBlock<LitFlareBlock> LIT_FLARE = REGISTER.register("lit_flare", () -> new LitFlareBlock(
        BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).noCollission().instabreak().sound(SoundType.CANDLE).lightLevel(state -> 14).pushReaction(PushReaction.DESTROY).noOcclusion()));

    private ModBlocks()
    {}
}
