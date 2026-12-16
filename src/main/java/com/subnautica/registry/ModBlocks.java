package com.subnautica.registry;

import com.subnautica.Subnautica;
import com.subnautica.block.FabricatorBlock;
import com.subnautica.block.LandPlantBlock;
import com.subnautica.block.LitFlareBlock;
import com.subnautica.block.OutcropBlock;
import com.subnautica.block.PrecursorGatewayBlock;
import com.subnautica.block.SeaPlantBlock;
import com.subnautica.block.TallSeaPlantBlock;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.ArrayList;
import java.util.List;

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
     * The flora, every plant the Crater grows, in the order the creative tab lists them. Models,
     * names and the feature that plants each come from {@code scripts/import-donor-flora.py}; what
     * is decided here is what kind of block each is and how much light it gives, which is what
     * lets a diver see anything below the reef, where P2 makes the water dark on purpose.
     */
    public static final List<DeferredBlock<? extends Block>> FLORA = new ArrayList<>();

    // Three ids from before the plants had their game names: Writing Weed, Creepvine, Bulb Bush.
    // A saved world stores blocks by id, so the ids stay.
    public static final DeferredBlock<SeaPlantBlock> RIBBON_WEED = sea("ribbon_weed", MapColor.COLOR_GREEN, 4);
    public static final DeferredBlock<TallSeaPlantBlock> KELP_FROND = tall("kelp_frond", MapColor.PLANT, 0);
    public static final DeferredBlock<SeaPlantBlock> GLOW_BULB = sea("glow_bulb", MapColor.COLOR_CYAN, 11);

    public static final DeferredBlock<SeaPlantBlock> ACID_MUSHROOM = sea("acid_mushroom", MapColor.COLOR_LIGHT_GREEN, 5);
    public static final DeferredBlock<SeaPlantBlock> BLOOD_GRASS = sea("blood_grass", MapColor.COLOR_RED, 0);
    public static final DeferredBlock<TallSeaPlantBlock> BLOODVINE = tall("bloodvine", MapColor.COLOR_RED, 7);
    public static final DeferredBlock<SeaPlantBlock> BLUE_PALM = sea("blue_palm", MapColor.COLOR_BLUE, 4);
    public static final DeferredBlock<SeaPlantBlock> BRAIN_CORAL = sea("brain_coral", MapColor.COLOR_PINK, 4);
    public static final DeferredBlock<SeaPlantBlock> CAVE_BUSH = sea("cave_bush", MapColor.COLOR_PURPLE, 4);
    public static final DeferredBlock<SeaPlantBlock> CORAL_SHELL_PLATE = sea("coral_shell_plate", MapColor.COLOR_BROWN, 3);
    public static final DeferredBlock<SeaPlantBlock> TABLE_CORAL = sea("table_coral", MapColor.SAND, 0);
    public static final DeferredBlock<SeaPlantBlock> DEEP_SHROOM = sea("deep_shroom", MapColor.COLOR_CYAN, 6);
    public static final DeferredBlock<SeaPlantBlock> EYE_STALK = sea("eye_stalk", MapColor.COLOR_YELLOW, 4);
    public static final DeferredBlock<SeaPlantBlock> FURLED_PAPYRUS = sea("furled_papyrus", MapColor.COLOR_RED, 4);
    public static final DeferredBlock<SeaPlantBlock> GABES_FEATHER = sea("gabes_feather", MapColor.COLOR_BLUE, 6);
    public static final DeferredBlock<SeaPlantBlock> GEL_SACK = sea("gel_sack", MapColor.COLOR_LIGHT_BLUE, 4);
    public static final DeferredBlock<SeaPlantBlock> GHOST_WEED = sea("ghost_weed", MapColor.COLOR_LIGHT_GREEN, 6);
    public static final DeferredBlock<SeaPlantBlock> JELLYSHROOM = sea("jellyshroom", MapColor.COLOR_MAGENTA, 10);
    public static final DeferredBlock<SeaPlantBlock> PYGMY_FAN = sea("pygmy_fan", MapColor.COLOR_GREEN, 3);
    public static final DeferredBlock<SeaPlantBlock> PURPLE_PINECONE = sea("purple_pinecone", MapColor.COLOR_PURPLE, 4);
    public static final DeferredBlock<SeaPlantBlock> REDWORT = sea("redwort", MapColor.COLOR_RED, 3);
    public static final DeferredBlock<SeaPlantBlock> REGRESS_SHELL = sea("regress_shell", MapColor.COLOR_PINK, 3);
    public static final DeferredBlock<SeaPlantBlock> ROUGE_CRADLE = sea("rouge_cradle", MapColor.COLOR_ORANGE, 3);
    public static final DeferredBlock<SeaPlantBlock> SEA_CROWN = sea("sea_crown", MapColor.COLOR_LIGHT_BLUE, 4);
    public static final DeferredBlock<SeaPlantBlock> SPOTTED_DOCKLEAF = sea("spotted_dockleaf", MapColor.COLOR_LIGHT_BLUE, 4);
    public static final DeferredBlock<SeaPlantBlock> SPOTTED_REEDS = sea("spotted_reeds", MapColor.COLOR_YELLOW, 3);
    public static final DeferredBlock<SeaPlantBlock> SULFUR_PLANT = sea("sulfur_plant", MapColor.COLOR_YELLOW, 0);
    public static final DeferredBlock<SeaPlantBlock> TREE_LEECH = sea("tree_leech", MapColor.COLOR_MAGENTA, 4);
    public static final DeferredBlock<SeaPlantBlock> VEINED_NETTLE = sea("veined_nettle", MapColor.COLOR_PURPLE, 3);
    public static final DeferredBlock<SeaPlantBlock> VIOLET_BEAU = sea("violet_beau", MapColor.COLOR_MAGENTA, 3);
    public static final DeferredBlock<SeaPlantBlock> GRUB_BASKET = sea("grub_basket", MapColor.COLOR_ORANGE, 5);

    public static final DeferredBlock<LandPlantBlock> SPECKLED_RATTLER = land("speckled_rattler", MapColor.COLOR_PURPLE, 4);
    public static final DeferredBlock<LandPlantBlock> VOXEL_SHRUB = land("voxel_shrub", MapColor.COLOR_RED, 3);
    public static final DeferredBlock<LandPlantBlock> MING_PLANT = land("ming_plant", MapColor.COLOR_GRAY, 4);
    public static final DeferredBlock<LandPlantBlock> FERN_PALM = land("fern_palm", MapColor.PLANT, 3);
    public static final DeferredBlock<LandPlantBlock> JAFFA_CUP = land("jaffa_cup", MapColor.COLOR_ORANGE, 4);
    public static final DeferredBlock<LandPlantBlock> LANTERN_TREE = land("lantern_tree", MapColor.PLANT, 6);
    public static final DeferredBlock<LandPlantBlock> MARBLEMELON_PLANT = land("marblemelon_plant", MapColor.PLANT, 0);
    public static final DeferredBlock<LandPlantBlock> BULBO_TREE = land("bulbo_tree", MapColor.COLOR_GREEN, 3);
    public static final DeferredBlock<LandPlantBlock> PINK_CAP = land("pink_cap", MapColor.COLOR_PINK, 5);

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

    private static BlockBehaviour.Properties plant(MapColor color, int light)
    {
        return BlockBehaviour.Properties.of().mapColor(color).sound(SoundType.WET_GRASS).pushReaction(PushReaction.DESTROY).lightLevel(state -> light);
    }

    private static DeferredBlock<SeaPlantBlock> sea(String id, MapColor color, int light)
    {
        return flora(REGISTER.register(id, () -> new SeaPlantBlock(plant(color, light), 14.0)));
    }

    private static DeferredBlock<TallSeaPlantBlock> tall(String id, MapColor color, int light)
    {
        return flora(REGISTER.register(id, () -> new TallSeaPlantBlock(plant(color, light))));
    }

    private static DeferredBlock<LandPlantBlock> land(String id, MapColor color, int light)
    {
        return flora(REGISTER.register(id, () -> new LandPlantBlock(plant(color, light).sound(SoundType.GRASS))));
    }

    private static <T extends Block> DeferredBlock<T> flora(DeferredBlock<T> block)
    {
        FLORA.add(block);
        return block;
    }
}
