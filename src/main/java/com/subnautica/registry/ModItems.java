package com.subnautica.registry;

import com.subnautica.Subnautica;
import com.subnautica.entity.AmpeelVariant;
import com.subnautica.entity.BleederVariant;
import com.subnautica.entity.CrabsnakeVariant;
import com.subnautica.entity.CrashfishVariant;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.FaunaVariant;
import com.subnautica.entity.MesmerVariant;
import com.subnautica.entity.PeeperVariant;
import com.subnautica.entity.StalkerVariant;
import com.subnautica.item.BatteryItem;
import com.subnautica.item.DivingMaskItem;
import com.subnautica.item.FaunaSpawnEggItem;
import com.subnautica.item.OxygenTankItem;
import com.subnautica.item.ScannerItem;
import com.subnautica.item.SeaglideItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

import java.util.EnumMap;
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

    /**
     * What the fabricator makes from them. Two for now: the first thing a diver builds out of
     * copper, and the first refined metal. P5 turns these into equipment.
     */
    public static final DeferredItem<Item> COPPER_WIRE = REGISTER.registerSimpleItem("copper_wire");
    public static final DeferredItem<Item> TITANIUM_INGOT = REGISTER.registerSimpleItem("titanium_ingot");

    /**
     * The second tank tier, and the proof that the survival loop knows nothing about item ids:
     * this is the same class with a different number, and no code outside this line changed to
     * make a diver able to breathe from it. 1800 ticks, 90 seconds, is the donor's value.
     */
    public static final DeferredItem<OxygenTankItem> HIGH_CAPACITY_O2_TANK = REGISTER.registerItem("high_capacity_o2_tank", properties -> new OxygenTankItem(properties, 1800));

    /**
     * Gear that moves the safe depth down. The base safe depth is 20 blocks, so a mask reaches 40
     * and a rebreather 60, which is the ladder the BetterDiving donor settled on.
     */
    public static final DeferredItem<DivingMaskItem> DIVING_MASK = REGISTER.registerItem("diving_mask", properties -> new DivingMaskItem(properties, 20));
    public static final DeferredItem<DivingMaskItem> REBREATHER = REGISTER.registerItem("rebreather", properties -> new DivingMaskItem(properties, 40));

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

    /** The outcrops as items, so they can be placed back and seen in the creative tab. */
    public static final DeferredItem<BlockItem> PRECURSOR_GATEWAY_FRAME = REGISTER.registerSimpleBlockItem(ModBlocks.PRECURSOR_GATEWAY_FRAME);
    public static final DeferredItem<BlockItem> LIMESTONE_OUTCROP = REGISTER.registerSimpleBlockItem(ModBlocks.LIMESTONE_OUTCROP);
    public static final DeferredItem<BlockItem> SANDSTONE_OUTCROP = REGISTER.registerSimpleBlockItem(ModBlocks.SANDSTONE_OUTCROP);
    public static final DeferredItem<BlockItem> FABRICATOR = REGISTER.registerSimpleBlockItem(ModBlocks.FABRICATOR);
    public static final DeferredItem<BlockItem> SHALE_OUTCROP = REGISTER.registerSimpleBlockItem(ModBlocks.SHALE_OUTCROP);

    /** The flora, so a diver can carry a frond home and plant it where they like. */
    public static final DeferredItem<BlockItem> RIBBON_WEED = REGISTER.registerSimpleBlockItem(ModBlocks.RIBBON_WEED);
    public static final DeferredItem<BlockItem> KELP_FROND = REGISTER.registerSimpleBlockItem(ModBlocks.KELP_FROND);
    public static final DeferredItem<BlockItem> GLOW_BULB = REGISTER.registerSimpleBlockItem(ModBlocks.GLOW_BULB);
    public static final DeferredItem<BlockItem> VOLCANIC_ROCK = REGISTER.registerSimpleBlockItem(ModBlocks.VOLCANIC_ROCK);
    public static final DeferredItem<BlockItem> MOLTEN_ROCK = REGISTER.registerSimpleBlockItem(ModBlocks.MOLTEN_ROCK);

    /**
     * 600 ticks, so 30 seconds of reserve air: the capacity the BetterDiving donor gave its
     * standard tank. Bigger tanks and the gear that carries them belong to P5. This one exists
     * because the survival loop needs something to breathe from, and something to be tested with.
     */
    public static final DeferredItem<OxygenTankItem> OXYGEN_TANK = REGISTER.registerItem("oxygen_tank", properties -> new OxygenTankItem(properties, 600));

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

    public static final Map<MesmerVariant, DeferredItem<Item>> MESMER_SPAWN_EGGS = registerVariantEggs("mesmer", ModEntities.MESMER, MesmerVariant.values(), MesmerVariant.class);

    public static final Map<AmpeelVariant, DeferredItem<Item>> AMPEEL_SPAWN_EGGS = registerVariantEggs("ampeel", ModEntities.AMPEEL, AmpeelVariant.values(), AmpeelVariant.class);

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
