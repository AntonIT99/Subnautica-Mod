package com.subnautica.registry;

import com.subnautica.Subnautica;
import com.subnautica.entity.AmpeelVariant;
import com.subnautica.entity.BiterVariant;
import com.subnautica.entity.BladderfishVariant;
import com.subnautica.entity.BleederVariant;
import com.subnautica.entity.BlighterVariant;
import com.subnautica.entity.BloodCrawlerVariant;
import com.subnautica.entity.BonesharkVariant;
import com.subnautica.entity.BoomerangVariant;
import com.subnautica.entity.CaveCrawlerVariant;
import com.subnautica.entity.CrabsnakeVariant;
import com.subnautica.entity.CrabsquidVariant;
import com.subnautica.entity.CrashfishVariant;
import com.subnautica.entity.CuddlefishVariant;
import com.subnautica.entity.EyeyeVariant;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.FaunaVariant;
import com.subnautica.entity.GasopodVariant;
import com.subnautica.entity.GhostLeviathanVariant;
import com.subnautica.entity.HolefishVariant;
import com.subnautica.entity.HoverfishVariant;
import com.subnautica.entity.LavaLarvaVariant;
import com.subnautica.entity.LavaLizardVariant;
import com.subnautica.entity.MesmerVariant;
import com.subnautica.entity.PeeperVariant;
import com.subnautica.entity.ReaperLeviathanVariant;
import com.subnautica.entity.ReefbackLeviathanVariant;
import com.subnautica.entity.ReginaldVariant;
import com.subnautica.entity.RiverProwlerVariant;
import com.subnautica.entity.RockgrubVariant;
import com.subnautica.entity.SandsharkVariant;
import com.subnautica.entity.SeaDragonLeviathanVariant;
import com.subnautica.entity.SeaEmperorBabyVariant;
import com.subnautica.entity.SeaEmperorLeviathanVariant;
import com.subnautica.entity.SeaTreaderLeviathanVariant;
import com.subnautica.entity.StalkerVariant;
import com.subnautica.entity.WarperVariant;
import com.subnautica.item.AirBladderItem;
import com.subnautica.item.BatteryItem;
import com.subnautica.item.ChipItem;
import com.subnautica.item.DiveSuitItem;
import com.subnautica.item.DivingMaskItem;
import com.subnautica.item.FaunaSpawnEggItem;
import com.subnautica.item.FinsItem;
import com.subnautica.item.FirstAidKitItem;
import com.subnautica.item.FlashlightItem;
import com.subnautica.item.KnifeItem;
import com.subnautica.item.OxygenTankItem;
import com.subnautica.item.RebreatherItem;
import com.subnautica.item.ScannerItem;
import com.subnautica.item.SeaglideItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tiers;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Item registry: the materials a diver gathers, the equipment that keeps them alive, and the items
 * that place the outcrops back down.
 *
 * <p>
 * The materials are this mod's own rather than vanilla's, diamond and gold included. Two
 * parallel economies - ours for titanium and copper, Minecraft's for diamond - would meet in P4's
 * fabricator and force every recipe to decide which diamond it meant. One set, one namespace.
 */
public final class ModItems
{
    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(Subnautica.MOD_ID);

    /**
     * What an outcrop yields. Which rock gives which material is a property of the rock and lives
     * in its loot table, so a dimension can be richer or poorer in one material without a new item
     * or a code change.
     *
     * <p>
     * Titanium comes back here deliberately: P0 removed it as a placeholder with a generated
     * texture and nothing behind it, and said the real material belongs to P3. This is it, with a
     * rock that drops it.
     */
    public static final DeferredItem<Item> TITANIUM = REGISTER.registerSimpleItem("titanium");
    public static final DeferredItem<Item> COPPER_ORE = REGISTER.registerSimpleItem("copper_ore");
    public static final DeferredItem<Item> SILVER_ORE = REGISTER.registerSimpleItem("silver_ore");
    public static final DeferredItem<Item> GOLD = REGISTER.registerSimpleItem("gold");
    public static final DeferredItem<Item> LEAD = REGISTER.registerSimpleItem("lead");
    public static final DeferredItem<Item> DIAMOND = REGISTER.registerSimpleItem("diamond");
    public static final DeferredItem<Item> LITHIUM = REGISTER.registerSimpleItem("lithium");

    public static final DeferredItem<Item> QUARTZ = REGISTER.registerSimpleItem("quartz");
    public static final DeferredItem<Item> SALT = REGISTER.registerSimpleItem("salt");
    public static final DeferredItem<Item> MAGNETITE = REGISTER.registerSimpleItem("magnetite");
    public static final DeferredItem<Item> RUBY = REGISTER.registerSimpleItem("ruby");
    public static final DeferredItem<Item> NICKEL_ORE = REGISTER.registerSimpleItem("nickel_ore");
    public static final DeferredItem<Item> CRYSTALLINE_SULFUR = REGISTER.registerSimpleItem("crystalline_sulfur");
    public static final DeferredItem<Item> KYANITE = REGISTER.registerSimpleItem("kyanite");
    public static final DeferredItem<Item> URANINITE_CRYSTAL = REGISTER.registerSimpleItem("uraninite_crystal");
    public static final DeferredItem<Item> METAL_SALVAGE = REGISTER.registerSimpleItem("metal_salvage");
    public static final DeferredItem<Item> CREEPVINE_SEED_CLUSTER = REGISTER.registerSimpleItem("creepvine_seed_cluster");
    public static final DeferredItem<Item> CAVE_SULFUR = REGISTER.registerSimpleItem("cave_sulfur");
    public static final DeferredItem<Item> BLOOD_OIL = REGISTER.registerSimpleItem("blood_oil");
    public static final DeferredItem<Item> STALKER_TOOTH = REGISTER.registerSimpleItem("stalker_tooth");
    public static final DeferredItem<Item> BLADDERFISH = REGISTER.registerSimpleItem("bladderfish");

    /** Components shared by the equipment and construction recipes. */
    public static final DeferredItem<Item> COPPER_WIRE = REGISTER.registerSimpleItem("copper_wire");
    public static final DeferredItem<Item> TITANIUM_INGOT = REGISTER.registerSimpleItem("titanium_ingot");
    public static final DeferredItem<Item> GLASS = REGISTER.registerSimpleItem("glass");
    public static final DeferredItem<Item> PLASTEEL_INGOT = REGISTER.registerSimpleItem("plasteel_ingot");
    public static final DeferredItem<Item> SILICONE_RUBBER = REGISTER.registerSimpleItem("silicone_rubber");
    public static final DeferredItem<Item> FIBER_MESH = REGISTER.registerSimpleItem("fiber_mesh");
    public static final DeferredItem<Item> LUBRICANT = REGISTER.registerSimpleItem("lubricant");
    public static final DeferredItem<Item> WIRING_KIT = REGISTER.registerSimpleItem("wiring_kit");
    public static final DeferredItem<Item> COMPUTER_CHIP = REGISTER.registerSimpleItem("computer_chip");
    public static final DeferredItem<Item> ADVANCED_WIRING_KIT = REGISTER.registerSimpleItem("advanced_wiring_kit");
    public static final DeferredItem<Item> ENAMELED_GLASS = REGISTER.registerSimpleItem("enameled_glass");
    public static final DeferredItem<Item> AEROGEL = REGISTER.registerSimpleItem("aerogel");
    public static final DeferredItem<Item> BENZENE = REGISTER.registerSimpleItem("benzene");
    public static final DeferredItem<Item> SYNTHETIC_FIBERS = REGISTER.registerSimpleItem("synthetic_fibers");
    public static final DeferredItem<Item> HYDROCHLORIC_ACID = REGISTER.registerSimpleItem("hydrochloric_acid");
    public static final DeferredItem<Item> POLYANILINE = REGISTER.registerSimpleItem("polyaniline");

    /**
     * The second tank tier, and the proof that the survival loop knows nothing about item ids:
     * this is the same class with a different number, and no code outside this line changed to
     * make a diver able to breathe from it. 1800 ticks, 90 seconds, is the donor's value.
     */
    public static final DeferredItem<OxygenTankItem> HIGH_CAPACITY_O2_TANK = REGISTER.registerItem("high_capacity_o2_tank", properties -> new OxygenTankItem(properties, "high_capacity", 1800, 0.05));

    /**
     * The top of the tank line, and the bottom of it for speed: 135 seconds of air for a tenth of
     * a diver's pace. Subnautica's own trade, and the one that makes the next line worth building.
     */
    public static final DeferredItem<OxygenTankItem> ULTRA_HIGH_CAPACITY_O2_TANK = REGISTER.registerItem("ultra_high_capacity_o2_tank",
        properties -> new OxygenTankItem(properties, "ultra_high_capacity", 2700, 0.10));

    /**
     * The same ninety seconds as the high capacity tank with none of its weight, bought with
     * materials rather than with speed. It exists so that a diver who has worked for it stops
     * having to choose.
     */
    public static final DeferredItem<OxygenTankItem> LIGHTWEIGHT_HIGH_CAPACITY_O2_TANK = REGISTER.registerItem("lightweight_high_capacity_o2_tank",
        properties -> new OxygenTankItem(properties, "lightweight", 1800, 0.0));

    /**
     * Gear that moves the safe depth down. The base safe depth is 20 blocks, so a mask reaches 40
     * and a rebreather 60, which is the ladder the BetterDiving donor settled on.
     */
    public static final DeferredItem<DivingMaskItem> DIVING_MASK = REGISTER.registerItem("diving_mask", properties -> new DivingMaskItem(properties, 20));
    public static final DeferredItem<RebreatherItem> REBREATHER = REGISTER.registerItem("rebreather", properties -> new RebreatherItem(properties, 40));

    /**
     * Charge in a box, and twice as much of it. The numbers are ticks of a tool running flat out,
     * so a battery is five seconds of glide and a power cell fifteen.
     */
    public static final DeferredItem<BatteryItem> BATTERY = REGISTER.registerItem("battery", properties -> new BatteryItem(properties, 100));
    public static final DeferredItem<BatteryItem> POWER_CELL = REGISTER.registerItem("power_cell", properties -> new BatteryItem(properties, 300));

    /** The first thing in this mod that spends power: about twenty seconds of travel when full. */
    public static final DeferredItem<SeaglideItem> SEAGLIDE = REGISTER.registerItem("seaglide", properties -> new SeaglideItem(properties, 400));

    /** Twenty scans on a full charge, which is a dive's worth of curiosity. */
    public static final DeferredItem<ScannerItem> SCANNER = REGISTER.registerItem("scanner", properties -> new ScannerItem(properties, 200));

    /**
     * Fins, three pairs of them. The numbers are the water-movement attribute vanilla's own Depth
     * Strider moves, so they behave like something Minecraft already knows how to do; {@link
     * com.subnautica.item.FinsItem} says why the felt speed is about half of what they read.
     *
     * <p>
     * Swim Charge Fins trade the top speed for a trickle of power into whatever is in hand, which
     * is the piece that makes a seaglide something a diver can live on rather than a battery they
     * have to plan around.
     */
    public static final DeferredItem<FinsItem> FINS = REGISTER.registerItem("fins", properties -> new FinsItem(properties, "standard", 0.20, false));
    public static final DeferredItem<FinsItem> ULTRA_GLIDE_FINS = REGISTER.registerItem("ultra_glide_fins", properties -> new FinsItem(properties, "ultra_glide", 0.45, false));
    public static final DeferredItem<FinsItem> SWIM_CHARGE_FINS = REGISTER.registerItem("swim_charge_fins", properties -> new FinsItem(properties, "swim_charge", 0.20, true));

    /**
     * The Reinforced Dive Suit: the first thing in the mod that makes a creature's bite survivable
     * rather than avoidable. It sits in the legs slot for now, which {@code docs/equipment.md} S2
     * records as the one compromise in the set.
     */
    public static final DeferredItem<DiveSuitItem> REINFORCED_DIVE_SUIT = REGISTER.registerItem("reinforced_dive_suit",
        properties -> new DiveSuitItem(ModArmorMaterials.REINFORCED_DIVE_SUIT, ArmorItem.Type.LEGGINGS, properties, 10));

    /**
     * The two blades. Both swing roughly twice as fast as a sword of the same tier and hit for
     * less, which is what a knife is: the thing in your hand while you work, not the thing you
     * draw. The Thermoblade cooks what it kills, which is the whole of its upgrade.
     */
    public static final DeferredItem<KnifeItem> SURVIVAL_KNIFE = REGISTER.registerItem("survival_knife", properties -> new KnifeItem(Tiers.IRON, properties, 1.0F, -1.6F, false));
    public static final DeferredItem<KnifeItem> THERMOBLADE = REGISTER.registerItem("thermoblade", properties -> new KnifeItem(Tiers.DIAMOND, properties, 1.0F, -1.6F, true));

    /** Two minutes of light on a full charge, and the only way to see into a cave down here. */
    public static final DeferredItem<FlashlightItem> FLASHLIGHT = REGISTER.registerItem("flashlight", properties -> new FlashlightItem(properties, 2400));

    /** A way up when the air and the charge are both gone. */
    public static final DeferredItem<AirBladderItem> AIR_BLADDER = REGISTER.registerItem("air_bladder", AirBladderItem::new);

    /** Five hearts for a kit, because Minecraft's answer - eat and wait - is no answer at depth. */
    public static final DeferredItem<FirstAidKitItem> FIRST_AID_KIT = REGISTER.registerItem("first_aid_kit", FirstAidKitItem::new);

    /**
     * The Compass: the first chip, and the first piece of equipment that is bought with a slot
     * rather than with a hand. Slotted in the gear screen, it puts a heading tape on the HUD; in
     * an inventory it does nothing at all, which is the point of a chip.
     */
    public static final DeferredItem<ChipItem> COMPASS = REGISTER.registerItem("compass", properties -> new ChipItem(properties, true));

    /** The outcrops as items, so they can be placed back and seen in the creative tab. */
    public static final DeferredItem<BlockItem> PRECURSOR_GATEWAY_FRAME = REGISTER.registerSimpleBlockItem(ModBlocks.PRECURSOR_GATEWAY_FRAME);
    public static final DeferredItem<BlockItem> LIMESTONE_OUTCROP = REGISTER.registerSimpleBlockItem(ModBlocks.LIMESTONE_OUTCROP);
    public static final DeferredItem<BlockItem> SANDSTONE_OUTCROP = REGISTER.registerSimpleBlockItem(ModBlocks.SANDSTONE_OUTCROP);
    public static final DeferredItem<BlockItem> FABRICATOR = REGISTER.registerSimpleBlockItem(ModBlocks.FABRICATOR);
    public static final DeferredItem<BlockItem> SHALE_OUTCROP = REGISTER.registerSimpleBlockItem(ModBlocks.SHALE_OUTCROP);

    /**
     * The flare, which is a block item rather than a tool: it is planted, and {@link
     * com.subnautica.block.LitFlareBlock} is why a light that moves with a diver is not what this
     * mod does. Stacks, because a trail of them is the point.
     */
    public static final DeferredItem<BlockItem> FLARE = REGISTER.registerItem("flare", properties -> new BlockItem(ModBlocks.LIT_FLARE.get(), properties.stacksTo(16)));

    /**
     * The flora, so a diver can carry a plant home and set it down where they like. One item per
     * plant in {@link ModBlocks#FLORA}, in the order they were registered.
     */
    public static final List<DeferredItem<BlockItem>> FLORA = ModBlocks.FLORA.stream().map(REGISTER::registerSimpleBlockItem).toList();
    public static final List<DeferredItem<BlockItem>> TERRAIN = ModBlocks.TERRAIN.stream().map(REGISTER::registerSimpleBlockItem).toList();
    public static final DeferredItem<BlockItem> VOLCANIC_ROCK = REGISTER.registerSimpleBlockItem(ModBlocks.VOLCANIC_ROCK);
    public static final DeferredItem<BlockItem> MOLTEN_ROCK = REGISTER.registerSimpleBlockItem(ModBlocks.MOLTEN_ROCK);

    /**
     * 600 ticks, so 30 seconds of reserve air: the capacity the BetterDiving donor gave its
     * standard tank. Bigger tanks and the gear that carries them belong to P5. This one exists
     * because the survival loop needs something to breathe from, and something to be tested with.
     */
    public static final DeferredItem<OxygenTankItem> OXYGEN_TANK = REGISTER.registerItem("oxygen_tank", properties -> new OxygenTankItem(properties, "standard", 600, 0.0));

    /**
     * One spawn egg per peeper model, so all three can be compared in the water with the donor
     * named on each. Spawn eggs are a deliberate act, so they ignore the natural-spawn feature
     * switch and the config's choice of model alike: the egg says which model, and nothing
     * overrides it.
     *
     * <p>
     * Registered from the variant list rather than written out, so retiring the comparison is a
     * matter of deleting variants.
     */
    public static final Map<PeeperVariant, DeferredItem<Item>> PEEPER_SPAWN_EGGS = registerVariantEggs("peeper", ModEntities.PEEPER, PeeperVariant.values(), PeeperVariant.class);

    public static final Map<BleederVariant, DeferredItem<Item>> BLEEDER_SPAWN_EGGS = registerVariantEggs("bleeder", ModEntities.BLEEDER, BleederVariant.values(), BleederVariant.class);

    public static final Map<CrashfishVariant, DeferredItem<Item>> CRASHFISH_SPAWN_EGGS = registerVariantEggs("crashfish", ModEntities.CRASHFISH, CrashfishVariant.values(), CrashfishVariant.class);

    public static final Map<StalkerVariant, DeferredItem<Item>> STALKER_SPAWN_EGGS = registerVariantEggs("stalker", ModEntities.STALKER, StalkerVariant.values(), StalkerVariant.class);

    public static final Map<CrabsnakeVariant, DeferredItem<Item>> CRABSNAKE_SPAWN_EGGS = registerVariantEggs("crabsnake", ModEntities.CRABSNAKE, CrabsnakeVariant.values(), CrabsnakeVariant.class);

    public static final Map<SandsharkVariant, DeferredItem<Item>> SANDSHARK_SPAWN_EGGS = registerVariantEggs("sandshark", ModEntities.SANDSHARK, SandsharkVariant.values(), SandsharkVariant.class);

    public static final Map<BladderfishVariant, DeferredItem<Item>> BLADDERFISH_SPAWN_EGGS = registerVariantEggs("bladderfish", ModEntities.BLADDERFISH, BladderfishVariant.values(),
        BladderfishVariant.class);

    public static final Map<HoverfishVariant, DeferredItem<Item>> HOVERFISH_SPAWN_EGGS = registerVariantEggs("hoverfish", ModEntities.HOVERFISH, HoverfishVariant.values(), HoverfishVariant.class);

    public static final Map<RockgrubVariant, DeferredItem<Item>> ROCKGRUB_SPAWN_EGGS = registerVariantEggs("rockgrub", ModEntities.ROCKGRUB, RockgrubVariant.values(), RockgrubVariant.class);

    public static final Map<CuddlefishVariant, DeferredItem<Item>> CUDDLEFISH_SPAWN_EGGS = registerVariantEggs("cuddlefish", ModEntities.CUDDLEFISH, CuddlefishVariant.values(),
        CuddlefishVariant.class);

    public static final Map<BoomerangVariant, DeferredItem<Item>> BOOMERANG_SPAWN_EGGS = registerVariantEggs("boomerang", ModEntities.BOOMERANG, BoomerangVariant.values(), BoomerangVariant.class);

    public static final Map<HolefishVariant, DeferredItem<Item>> HOLEFISH_SPAWN_EGGS = registerVariantEggs("holefish", ModEntities.HOLEFISH, HolefishVariant.values(), HolefishVariant.class);

    public static final Map<ReginaldVariant, DeferredItem<Item>> REGINALD_SPAWN_EGGS = registerVariantEggs("reginald", ModEntities.REGINALD, ReginaldVariant.values(), ReginaldVariant.class);

    public static final Map<EyeyeVariant, DeferredItem<Item>> EYEYE_SPAWN_EGGS = registerVariantEggs("eyeye", ModEntities.EYEYE, EyeyeVariant.values(), EyeyeVariant.class);

    public static final Map<MesmerVariant, DeferredItem<Item>> MESMER_SPAWN_EGGS = registerVariantEggs("mesmer", ModEntities.MESMER, MesmerVariant.values(), MesmerVariant.class);

    public static final Map<BiterVariant, DeferredItem<Item>> BITER_SPAWN_EGGS = registerVariantEggs("biter", ModEntities.BITER, BiterVariant.values(), BiterVariant.class);

    public static final Map<BlighterVariant, DeferredItem<Item>> BLIGHTER_SPAWN_EGGS = registerVariantEggs("blighter", ModEntities.BLIGHTER, BlighterVariant.values(), BlighterVariant.class);

    public static final Map<CaveCrawlerVariant, DeferredItem<Item>> CAVE_CRAWLER_SPAWN_EGGS = registerVariantEggs("cave_crawler", ModEntities.CAVE_CRAWLER, CaveCrawlerVariant.values(),
        CaveCrawlerVariant.class);

    public static final Map<BloodCrawlerVariant, DeferredItem<Item>> BLOOD_CRAWLER_SPAWN_EGGS = registerVariantEggs("blood_crawler", ModEntities.BLOOD_CRAWLER, BloodCrawlerVariant.values(),
        BloodCrawlerVariant.class);

    public static final Map<LavaLarvaVariant, DeferredItem<Item>> LAVA_LARVA_SPAWN_EGGS = registerVariantEggs("lava_larva", ModEntities.LAVA_LARVA, LavaLarvaVariant.values(), LavaLarvaVariant.class);

    public static final Map<LavaLizardVariant, DeferredItem<Item>> LAVA_LIZARD_SPAWN_EGGS = registerVariantEggs("lava_lizard", ModEntities.LAVA_LIZARD, LavaLizardVariant.values(),
        LavaLizardVariant.class);

    public static final Map<BonesharkVariant, DeferredItem<Item>> BONESHARK_SPAWN_EGGS = registerVariantEggs("boneshark", ModEntities.BONESHARK, BonesharkVariant.values(), BonesharkVariant.class);

    public static final Map<RiverProwlerVariant, DeferredItem<Item>> RIVER_PROWLER_SPAWN_EGGS = registerVariantEggs("river_prowler", ModEntities.RIVER_PROWLER, RiverProwlerVariant.values(),
        RiverProwlerVariant.class);

    public static final Map<WarperVariant, DeferredItem<Item>> WARPER_SPAWN_EGGS = registerVariantEggs("warper", ModEntities.WARPER, WarperVariant.values(), WarperVariant.class);

    public static final Map<GasopodVariant, DeferredItem<Item>> GASOPOD_SPAWN_EGGS = registerVariantEggs("gasopod", ModEntities.GASOPOD, GasopodVariant.values(), GasopodVariant.class);

    public static final Map<CrabsquidVariant, DeferredItem<Item>> CRABSQUID_SPAWN_EGGS = registerVariantEggs("crabsquid", ModEntities.CRABSQUID, CrabsquidVariant.values(), CrabsquidVariant.class);

    public static final Map<AmpeelVariant, DeferredItem<Item>> AMPEEL_SPAWN_EGGS = registerVariantEggs("ampeel", ModEntities.AMPEEL, AmpeelVariant.values(), AmpeelVariant.class);

    public static final Map<ReaperLeviathanVariant, DeferredItem<Item>> REAPER_LEVIATHAN_SPAWN_EGGS = registerVariantEggs("reaper_leviathan", ModEntities.REAPER_LEVIATHAN,
        ReaperLeviathanVariant.values(), ReaperLeviathanVariant.class);

    public static final Map<GhostLeviathanVariant, DeferredItem<Item>> GHOST_LEVIATHAN_SPAWN_EGGS = registerVariantEggs("ghost_leviathan", ModEntities.GHOST_LEVIATHAN, GhostLeviathanVariant.values(),
        GhostLeviathanVariant.class);

    public static final Map<SeaDragonLeviathanVariant, DeferredItem<Item>> SEA_DRAGON_LEVIATHAN_SPAWN_EGGS = registerVariantEggs("sea_dragon_leviathan", ModEntities.SEA_DRAGON_LEVIATHAN,
        SeaDragonLeviathanVariant.values(), SeaDragonLeviathanVariant.class);

    public static final Map<ReefbackLeviathanVariant, DeferredItem<Item>> REEFBACK_LEVIATHAN_SPAWN_EGGS = registerVariantEggs("reefback_leviathan", ModEntities.REEFBACK_LEVIATHAN,
        ReefbackLeviathanVariant.values(), ReefbackLeviathanVariant.class);

    public static final Map<SeaTreaderLeviathanVariant, DeferredItem<Item>> SEA_TREADER_LEVIATHAN_SPAWN_EGGS = registerVariantEggs("sea_treader_leviathan", ModEntities.SEA_TREADER_LEVIATHAN,
        SeaTreaderLeviathanVariant.values(), SeaTreaderLeviathanVariant.class);

    public static final Map<SeaEmperorLeviathanVariant, DeferredItem<Item>> SEA_EMPEROR_LEVIATHAN_SPAWN_EGGS = registerVariantEggs("sea_emperor_leviathan", ModEntities.SEA_EMPEROR_LEVIATHAN,
        SeaEmperorLeviathanVariant.values(), SeaEmperorLeviathanVariant.class);

    public static final Map<SeaEmperorBabyVariant, DeferredItem<Item>> SEA_EMPEROR_BABY_SPAWN_EGGS = registerVariantEggs("sea_emperor_baby", ModEntities.SEA_EMPEROR_BABY,
        SeaEmperorBabyVariant.values(), SeaEmperorBabyVariant.class);

    /**
     * One spawn egg per donor model of a species whose model is still being chosen, so all of
     * them can be put in the water at once and judged. Registered from the variant list rather
     * than written out, so retiring a comparison is a matter of deleting variants.
     */
    private static <V extends Enum<V> & FaunaVariant> Map<V, DeferredItem<Item>> registerVariantEggs(String species, Supplier<? extends EntityType<? extends Fauna>> type, V[] variants, Class<V> kind)
    {
        Map<V, DeferredItem<Item>> eggs = new EnumMap<>(kind);
        for (V variant : variants)
        {
            eggs.put(variant, REGISTER.register(variant.key() + "_" + species + "_spawn_egg", () -> new FaunaSpawnEggItem(type, species, variant)));
        }
        return Map.copyOf(eggs);
    }

    private ModItems()
    {}
}
