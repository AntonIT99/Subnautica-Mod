package com.subnautica.registry;

import com.subnautica.Subnautica;
import com.subnautica.block.FabricatorBlock;
import com.subnautica.block.HangingSeaPlantBlock;
import com.subnautica.block.LandPlantBlock;
import com.subnautica.block.LitFlareBlock;
import com.subnautica.block.OutcropBlock;
import com.subnautica.block.PrecursorGatewayBlock;
import com.subnautica.block.SeaPlantBlock;
import com.subnautica.block.TallSeaPlantBlock;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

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

    // An outcrop's numbers are its model's width and height in sixteenths, then the light it gives:
    // scripts/import-donor-ores.py prints the first two when it writes the models.

    /** Titanium and copper: the first two materials a diver meets, and the ones P4 needs first. */
    public static final DeferredBlock<OutcropBlock> LIMESTONE_OUTCROP = REGISTER.register("limestone_outcrop", () -> new OutcropBlock(MapColor.SAND, 14, 10, 0));

    /** Lead, silver and gold: the middle tier, for tools and electronics. */
    public static final DeferredBlock<OutcropBlock> SANDSTONE_OUTCROP = REGISTER.register("sandstone_outcrop", () -> new OutcropBlock(MapColor.TERRACOTTA_ORANGE, 12, 7, 0));

    /** Diamond, lithium and gold: the deep tier, worth the dive that reaches it. */
    public static final DeferredBlock<OutcropBlock> SHALE_OUTCROP = REGISTER.register("shale_outcrop", () -> new OutcropBlock(MapColor.DEEPSLATE, 12, 7, 0));

    // These deposits have guaranteed drops so depth and location determine what a diver can find.
    public static final DeferredBlock<OutcropBlock> QUARTZ_DEPOSIT = REGISTER.register("quartz_deposit", () -> new OutcropBlock(MapColor.QUARTZ, 8, 12, 0));
    public static final DeferredBlock<OutcropBlock> SALT_DEPOSIT = REGISTER.register("salt_deposit", () -> new OutcropBlock(MapColor.TERRACOTTA_WHITE, 12, 5, 0));
    public static final DeferredBlock<OutcropBlock> MAGNETITE_DEPOSIT = REGISTER.register("magnetite_deposit", () -> new OutcropBlock(MapColor.COLOR_PURPLE, 10, 9, 0));
    public static final DeferredBlock<OutcropBlock> RUBY_DEPOSIT = REGISTER.register("ruby_deposit", () -> new OutcropBlock(MapColor.COLOR_RED, 8, 12, 0));
    public static final DeferredBlock<OutcropBlock> NICKEL_ORE_DEPOSIT = REGISTER.register("nickel_ore_deposit", () -> new OutcropBlock(MapColor.TERRACOTTA_GREEN, 11, 7, 0));
    public static final DeferredBlock<OutcropBlock> CRYSTALLINE_SULFUR_DEPOSIT = REGISTER.register("crystalline_sulfur_deposit", () -> new OutcropBlock(MapColor.COLOR_YELLOW, 7, 10, 0));
    public static final DeferredBlock<OutcropBlock> KYANITE_DEPOSIT = REGISTER.register("kyanite_deposit", () -> new OutcropBlock(MapColor.COLOR_BLUE, 8, 14, 5));
    public static final DeferredBlock<OutcropBlock> URANINITE_CRYSTAL_DEPOSIT = REGISTER.register("uraninite_crystal_deposit", () -> new OutcropBlock(MapColor.COLOR_LIGHT_GREEN, 10, 7, 6));
    public static final DeferredBlock<OutcropBlock> METAL_SALVAGE_SCRAP = REGISTER.register("metal_salvage_scrap", () -> new OutcropBlock(MapColor.METAL, 12, 3, 0));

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

    // From Subnautica Ember (se), which has the plants the 4546B pack does not.
    public static final DeferredBlock<TallSeaPlantBlock> ANCHOR_PODS = tall("anchor_pods", MapColor.COLOR_LIGHT_BLUE, 3);
    public static final DeferredBlock<TallSeaPlantBlock> BLOODROOT = tall("bloodroot", MapColor.COLOR_RED, 3);
    public static final DeferredBlock<SeaPlantBlock> BRINE_LILY = sea("brine_lily", MapColor.COLOR_LIGHT_GREEN, 8);
    public static final DeferredBlock<SeaPlantBlock> CRAB_CLAW_KELP = sea("crab_claw_kelp", MapColor.COLOR_LIGHT_BLUE, 6);
    public static final DeferredBlock<SeaPlantBlock> SPIKED_HORN_GRASS = sea("spiked_horn_grass", MapColor.COLOR_BLUE, 3);
    public static final DeferredBlock<SeaPlantBlock> TIGER_PLANT = sea("tiger_plant", MapColor.COLOR_ORANGE, 4);
    public static final DeferredBlock<SeaPlantBlock> JORDIS_TUNG = sea("jordis_tung", MapColor.COLOR_PINK, 6);
    public static final DeferredBlock<SeaPlantBlock> PYROCORAL = sea("pyrocoral", MapColor.COLOR_ORANGE, 9);
    public static final DeferredBlock<SeaPlantBlock> MEMBRAIN_TREE = sea("membrain_tree", MapColor.COLOR_PURPLE, 6);
    public static final DeferredBlock<SeaPlantBlock> EARTHEN_CORAL_TUBES = sea("earthen_coral_tubes", MapColor.TERRACOTTA_BROWN, 2);
    public static final DeferredBlock<SeaPlantBlock> GREEN_TABLE_CORAL = sea("green_table_coral", MapColor.COLOR_GREEN, 4);
    public static final DeferredBlock<HangingSeaPlantBlock> DROOPING_STINGERS = hanging("drooping_stingers", MapColor.COLOR_LIGHT_BLUE, 7);
    public static final DeferredBlock<HangingSeaPlantBlock> COVE_TREE_TENDRIL = hanging("cove_tree_tendril", MapColor.COLOR_CYAN, 5);

    /**
     * Ground and the bodies of the giant growths, also from se. None has a name in the game - a
     * sand is not something it names - so the names are ours, and docs/implemented.md says so.
     * Sand that does not fall, because a seabed that slid into every cave under it would empty
     * them.
     */
    public static final List<DeferredBlock<? extends Block>> TERRAIN = new ArrayList<>();
    public static final DeferredBlock<Block> SAFE_SHALLOWS_SAND = terrain("safe_shallows_sand", () -> new Block(sand(MapColor.SAND)));
    public static final DeferredBlock<Block> GRASSY_PLATEAUS_SAND = terrain("grassy_plateaus_sand", () -> new Block(sand(MapColor.COLOR_ORANGE)));
    public static final DeferredBlock<Block> GRASSY_PLATEAUS_ROCK = terrain("grassy_plateaus_rock", () -> new Block(rock(MapColor.TERRACOTTA_RED)));
    public static final DeferredBlock<Block> KELP_MOSS = terrain("kelp_moss", () -> new Block(sand(MapColor.PLANT).sound(SoundType.MOSS)));
    public static final DeferredBlock<RotatedPillarBlock> TREE_MUSHROOM_STEM = terrain("tree_mushroom_stem", () -> new RotatedPillarBlock(wood(MapColor.TERRACOTTA_WHITE, 0)));
    public static final DeferredBlock<Block> TREE_MUSHROOM = terrain("tree_mushroom", () -> new Block(wood(MapColor.COLOR_PURPLE, 3)));
    public static final DeferredBlock<Block> GIANT_CORAL_TUBES = terrain("giant_coral_tubes", () -> new Block(rock(MapColor.COLOR_LIGHT_BLUE).strength(1.0F, 3.0F).sound(SoundType.CORAL_BLOCK)));
    public static final DeferredBlock<RotatedPillarBlock> GIANT_COVE_TREE = terrain("giant_cove_tree", () -> new RotatedPillarBlock(wood(MapColor.COLOR_BLACK, 0)));
    public static final DeferredBlock<Block> COVE_TREE_GEL_SACK = terrain("cove_tree_gel_sack", () -> new Block(wood(MapColor.COLOR_CYAN, 15).sound(SoundType.SLIME_BLOCK).strength(0.3F)));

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

    private static DeferredBlock<HangingSeaPlantBlock> hanging(String id, MapColor color, int light)
    {
        return flora(REGISTER.register(id, () -> new HangingSeaPlantBlock(plant(color, light), 14.0)));
    }

    private static BlockBehaviour.Properties sand(MapColor color)
    {
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.5F).sound(SoundType.SAND);
    }

    private static BlockBehaviour.Properties rock(MapColor color)
    {
        return BlockBehaviour.Properties.of().mapColor(color).strength(1.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties wood(MapColor color, int light)
    {
        return BlockBehaviour.Properties.of().mapColor(color).strength(2.0F).sound(SoundType.WOOD).lightLevel(state -> light);
    }

    private static <T extends Block> DeferredBlock<T> terrain(String id, Supplier<T> block)
    {
        DeferredBlock<T> registered = REGISTER.register(id, block);
        TERRAIN.add(registered);
        return registered;
    }

    private static <T extends Block> DeferredBlock<T> flora(DeferredBlock<T> block)
    {
        FLORA.add(block);
        return block;
    }
}
