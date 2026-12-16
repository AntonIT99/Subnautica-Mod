package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.entity.Ampeel;
import com.subnautica.entity.Bleeder;
import com.subnautica.entity.BleederVariant;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.FaunaVariant;
import com.subnautica.entity.Peeper;
import com.subnautica.entity.PeeperVariant;
import com.subnautica.entity.Stalker;
import com.subnautica.registry.ModEntities;
import com.subnautica.registry.ModItems;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredItem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cod;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The fauna, checked where it swims rather than where it is declared.
 *
 * <p>
 * The split mirrors the flora tests: one pair for whether a creature may appear at all, which is
 * the dimension's decision, and the rest for what happens once it may. The pair matters more here
 * than it did for plants, because a spawn that silently never happens and a spawn that is
 * correctly suppressed look identical from outside.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FaunaTests
{
    /** Where in the three-by-three template the water sits. */
    private static final BlockPos WET = new BlockPos(1, 1, 1);

    /** Long enough for the air supply to be handled a few times, short enough to stay quick. */
    private static final int SETTLE_TICKS = 40;

    private FaunaTests()
    {}

    /** The opt-in. The test dimension asked for nothing, so nothing may spawn there by itself. */
    @GameTest(template = "empty")
    public static void nothingSpawnsNaturallyWhereNobodyOptedIn(GameTestHelper helper)
    {
        flood(helper);

        helper.assertFalse(canSpawn(helper, MobSpawnType.NATURAL), "a peeper spawned in a dimension that never opted in");
        helper.succeed();
    }

    /**
     * The other half, and the reason the switch is read only for natural spawns: someone holding a
     * spawn egg has already said yes, so the dimension is not asked again.
     */
    @GameTest(template = "empty")
    public static void aSpawnEggDoesNotAskTheDimension(GameTestHelper helper)
    {
        flood(helper);

        helper.assertTrue(canSpawn(helper, MobSpawnType.SPAWN_EGG), "a spawn egg was refused by the natural-spawn switch");
        helper.succeed();
    }

    /**
     * The crowd limit counts its own species only, and only for natural spawns: three stalkers
     * crowd out a fourth, a peeper is not crowded by them, and a spawn egg is never refused.
     */
    @GameTest(template = "empty")
    public static void aCrowdOfItsOwnKindStopsANaturalSpawn(GameTestHelper helper)
    {
        flood(helper);
        ServerLevel level = helper.getLevel();
        BlockPos here = helper.absolutePos(WET);
        EntityType<Stalker> stalker = ModEntities.STALKER.get();
        EntityType<Peeper> peeper = ModEntities.PEEPER.get();
        // Other tests run beside this one in the same world, so the limits are counted from
        // whatever is already near; the test runs within one tick, so that count holds.
        int limit = near(level, stalker, here) + 3;
        int peepers = near(level, peeper, here) + 1;
        helper.assertFalse(Fauna.crowded(stalker, level, MobSpawnType.NATURAL, here, limit), "the spot was crowded before any stalker came");
        List<Stalker> crowd = new ArrayList<>();
        for (int i = 0; i < 3; i++)
        {
            crowd.add(helper.spawn(stalker, WET));
        }
        helper.assertTrue(Fauna.crowded(stalker, level, MobSpawnType.NATURAL, here, limit), "a fourth stalker could spawn beside three");
        helper.assertFalse(Fauna.crowded(stalker, level, MobSpawnType.SPAWN_EGG, here, limit), "a spawn egg was refused for a crowd");
        helper.assertFalse(Fauna.crowded(peeper, level, MobSpawnType.NATURAL, here, peepers), "stalkers crowded out a peeper");
        // Hunters left alive outlast the test and scatter the prey in the tests beside it.
        crowd.forEach(Stalker::discard);
        helper.succeed();
    }

    private static int near(ServerLevel level, EntityType<?> type, BlockPos pos)
    {
        return level.getEntities(type, new AABB(pos).inflate(Fauna.CROWD_RADIUS), entity -> true).size();
    }

    /** Fish need water, and need it over their heads as well as around them. */
    @GameTest(template = "empty")
    public static void aPeeperNeedsWaterOverIt(GameTestHelper helper)
    {
        helper.setBlock(WET, Blocks.WATER);

        helper.assertFalse(canSpawn(helper, MobSpawnType.SPAWN_EGG), "a peeper spawned in a single wet block with air above it");
        helper.succeed();
    }

    /**
     * What the creature is once it exists: alive after a while, still wet, and with its air
     * untouched.
     *
     * <p>
     * Not {@code canBreatheUnderwater}, which is false for every vanilla fish too: a
     * {@link net.minecraft.world.entity.animal.WaterAnimal} does not breathe water, it refills its
     * air while submerged and drowns on land. Asserting the flag would have tested a name; this
     * asserts the behaviour the fish actually depends on.
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aPeeperIsAtHomeUnderWater(GameTestHelper helper)
    {
        flood(helper);
        Peeper peeper = helper.spawn(ModEntities.PEEPER.get(), WET);
        helper.assertValueEqual(peeper.getMaxHealth(), 3.0F, "the peeper's health");

        helper.startSequence().thenExecuteAfter(SETTLE_TICKS, () ->
        {
            helper.assertTrue(peeper.isAlive(), "the peeper did not survive its first seconds in water");
            helper.assertTrue(peeper.isInWater(), "the peeper left the water it was put in");
            helper.assertValueEqual(peeper.getAirSupply(), peeper.getMaxAirSupply(), "the peeper's air under water");
        }).thenSucceed();
    }

    /**
     * That the creature is actually in the world's data. The code above would pass just as well
     * with a peeper no biome has ever heard of, which is the quiet way a mob never appears.
     */
    @GameTest(template = "empty")
    public static void theShallowsAndTheKelpAskForPeepers(GameTestHelper helper)
    {
        helper.assertTrue(spawnsPeepers(helper, "safe_shallows"), "the safe shallows ask for no peepers");
        helper.assertTrue(spawnsPeepers(helper, "kelp_forest"), "the kelp forest asks for no peepers");
        helper.assertFalse(spawnsPeepers(helper, "lava_zone"), "the lava zone asks for peepers, which do not live there");
        helper.succeed();
    }

    /**
     * The variant survives being written down and read back, and nonsense does not crash anything.
     *
     * <p>
     * Both halves matter while three models are being compared: the id arrives from command NBT
     * that a person typed, and it is the only thing deciding which model a fish wears.
     */
    @GameTest(template = "empty")
    public static void aPeeperRemembersWhichModelItWears(GameTestHelper helper)
    {
        flood(helper);
        Peeper peeper = helper.spawn(ModEntities.PEEPER.get(), WET);
        helper.assertValueEqual(peeper.variant(), PeeperVariant.FLOW, "a peeper's model before anything set one");

        CompoundTag tag = new CompoundTag();
        tag.putInt("Variant", PeeperVariant.LOSTRIVER.ordinal());
        peeper.readAdditionalSaveData(tag);
        helper.assertValueEqual(peeper.variant(), PeeperVariant.LOSTRIVER, "the model a peeper was told to wear");

        CompoundTag written = new CompoundTag();
        peeper.addAdditionalSaveData(written);
        helper.assertValueEqual(written.getInt("Variant"), PeeperVariant.LOSTRIVER.ordinal(), "the model written back out");

        tag.putInt("Variant", 99);
        peeper.readAdditionalSaveData(tag);
        helper.assertValueEqual(peeper.variant(), PeeperVariant.FLOW, "the model after being handed nonsense");
        helper.succeed();
    }

    /** Natural groups mix configured variants, while an egg carries a specific variant. */
    @GameTest(template = "empty")
    public static void theWorldPicksAModelAndAnEggOverrulesIt(GameTestHelper helper)
    {
        flood(helper);
        DifficultyInstance difficulty = new DifficultyInstance(Difficulty.NORMAL, 0L, 0L, 0.0F);

        List<PeeperVariant> enabled = SubnauticaConfig.naturalPeeperModels();
        Set<FaunaVariant> spawned = new HashSet<>();
        RandomSource seeds = RandomSource.create(7);
        SpawnGroupData group = null;
        int samples = enabled.size() == 1 ? 1 : 128;
        for (int i = 0; i < samples; i++)
        {
            Peeper natural = Objects.requireNonNull(ModEntities.PEEPER.get().create(helper.getLevel()));
            natural.getRandom().setSeed(seeds.nextLong());
            group = natural.finalizeSpawn(helper.getLevel(), difficulty, MobSpawnType.NATURAL, group);
            spawned.add(natural.variant());
        }
        helper.assertValueEqual(spawned, Set.copyOf(enabled), "the models the world used in a naturally spawned group");

        Peeper fromEgg = helper.spawn(ModEntities.PEEPER.get(), WET);
        CompoundTag asked = new CompoundTag();
        asked.putInt("Variant", PeeperVariant.ZOLI.ordinal());
        fromEgg.readAdditionalSaveData(asked);
        fromEgg.finalizeSpawn(helper.getLevel(), difficulty, MobSpawnType.SPAWN_EGG, null);
        helper.assertValueEqual(fromEgg.variant(), PeeperVariant.ZOLI, "the model an egg asked for");
        helper.succeed();
    }

    /** Every egg carries its own model, which a copy-and-paste slip would quietly undo. */
    @GameTest(template = "empty")
    public static void eachEggCarriesItsOwnModel(GameTestHelper helper)
    {
        eachEggCarriesItsOwnModel(helper, ModItems.PEEPER_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.BLEEDER_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.CRASHFISH_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.STALKER_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.AMPEEL_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.MESMER_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.CRABSNAKE_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.SANDSHARK_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.BLADDERFISH_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.HOVERFISH_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.ROCKGRUB_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.CUDDLEFISH_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.BOOMERANG_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.HOLEFISH_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.REGINALD_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.EYEYE_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.BITER_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.BLIGHTER_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.CAVE_CRAWLER_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.BLOOD_CRAWLER_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.LAVA_LARVA_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.LAVA_LIZARD_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.BONESHARK_SPAWN_EGGS);
        eachEggCarriesItsOwnModel(helper, ModItems.CRABSQUID_SPAWN_EGGS);
        helper.succeed();
    }

    private static void eachEggCarriesItsOwnModel(GameTestHelper helper, Map<? extends FaunaVariant, DeferredItem<Item>> eggs)
    {
        for (Map.Entry<? extends FaunaVariant, DeferredItem<Item>> egg : eggs.entrySet())
        {
            FaunaVariant variant = egg.getKey();
            CustomData data = egg.getValue().get().getDefaultInstance().get(DataComponents.ENTITY_DATA);
            helper.assertTrue(data != null, "the " + variant.key() + " egg carries no entity data at all");
            helper.assertValueEqual(data.copyTag().getInt("Variant"), variant.ordinal(), "the model inside the " + variant.key() + " egg");
        }
    }

    /**
     * The donor is named on the egg.
     *
     * <p>
     * Tested rather than looked at, because a tooltip needs a mouse held still over an item and
     * the development bridge cannot hold a mouse. The assertion reads the translation arguments
     * instead of the rendered line, so it does not depend on a language file being loaded.
     */
    @GameTest(template = "empty")
    public static void eachEggNamesItsDonor(GameTestHelper helper)
    {
        eachEggNamesItsDonor(helper, ModItems.PEEPER_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.BLEEDER_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.CRASHFISH_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.STALKER_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.AMPEEL_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.MESMER_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.CRABSNAKE_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.SANDSHARK_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.BLADDERFISH_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.HOVERFISH_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.ROCKGRUB_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.CUDDLEFISH_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.BOOMERANG_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.HOLEFISH_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.REGINALD_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.EYEYE_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.BITER_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.BLIGHTER_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.CAVE_CRAWLER_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.BLOOD_CRAWLER_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.LAVA_LARVA_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.LAVA_LIZARD_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.BONESHARK_SPAWN_EGGS);
        eachEggNamesItsDonor(helper, ModItems.CRABSQUID_SPAWN_EGGS);
        helper.succeed();
    }

    private static void eachEggNamesItsDonor(GameTestHelper helper, Map<? extends FaunaVariant, DeferredItem<Item>> eggs)
    {
        for (Map.Entry<? extends FaunaVariant, DeferredItem<Item>> egg : eggs.entrySet())
        {
            FaunaVariant variant = egg.getKey();
            ItemStack stack = egg.getValue().get().getDefaultInstance();
            List<Component> lines = new ArrayList<>();
            stack.getItem().appendHoverText(stack, Item.TooltipContext.EMPTY, lines, TooltipFlag.NORMAL);

            helper.assertTrue(mentions(lines, variant.donor()), "the " + variant.key() + " egg does not name its donor");
            helper.assertTrue(mentions(lines, variant.licence()), "the " + variant.key() + " egg does not name its licence");
        }
    }

    /**
     * The bleeder hunts and the peeper does not, which is the whole difference between them.
     *
     * <p>
     * Asserted on the attribute rather than by waiting for a bite, because a bite needs a player
     * in the water and several seconds of pathfinding, and the thing worth protecting is that the
     * species was built as a hunter at all.
     */
    @GameTest(template = "empty")
    public static void theBleederIsArmedAndThePeeperIsNot(GameTestHelper helper)
    {
        flood(helper);
        Bleeder bleeder = helper.spawn(ModEntities.BLEEDER.get(), WET);
        helper.assertTrue(bleeder.getAttribute(Attributes.ATTACK_DAMAGE) != null && bleeder.getAttributeValue(Attributes.ATTACK_DAMAGE) > 0.0D, "a bleeder that cannot bite");

        Peeper peeper = helper.spawn(ModEntities.PEEPER.get(), WET);
        helper.assertTrue(peeper.getAttribute(Attributes.ATTACK_DAMAGE) == null, "a peeper that can bite");
        helper.succeed();
    }

    /** The world's choice reaches the bleeder too, and its eggs still overrule it. */
    @GameTest(template = "empty")
    public static void theWorldPicksABleederModelToo(GameTestHelper helper)
    {
        flood(helper);
        DifficultyInstance difficulty = new DifficultyInstance(Difficulty.NORMAL, 0L, 0L, 0.0F);

        Bleeder natural = helper.spawn(ModEntities.BLEEDER.get(), WET);
        natural.finalizeSpawn(helper.getLevel(), difficulty, MobSpawnType.NATURAL, null);
        helper.assertTrue(SubnauticaConfig.naturalBleederModels().contains(natural.variant()), "the world gave a naturally spawned bleeder a disabled model");

        Bleeder fromEgg = helper.spawn(ModEntities.BLEEDER.get(), WET);
        CompoundTag asked = new CompoundTag();
        asked.putInt("Variant", BleederVariant.MCNAUTICA.ordinal());
        fromEgg.readAdditionalSaveData(asked);
        fromEgg.finalizeSpawn(helper.getLevel(), difficulty, MobSpawnType.SPAWN_EGG, null);
        helper.assertValueEqual(fromEgg.variant(), BleederVariant.MCNAUTICA, "the model an egg asked for");
        helper.succeed();
    }

    /**
     * A hunter given a target actually bites it.
     *
     * <p>
     * The target is set by hand and the prey is put within reach, so this asks one thing only:
     * whether the melee goal lands a blow. Finding its own target and swimming over are separate
     * questions, and mixing them in would make a failure say nothing about which broke.
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aHunterBitesWhatItIsAimingAt(GameTestHelper helper)
    {
        flood(helper);
        Stalker stalker = helper.spawn(ModEntities.STALKER.get(), WET);
        Cod prey = helper.spawn(EntityType.COD, new BlockPos(2, 1, 1));
        float before = prey.getHealth();
        stalker.setTarget(prey);
        helper.succeedWhen(() -> helper.assertTrue(prey.isDeadOrDying() || prey.getHealth() < before, "the stalker never bit what it was aiming at"));
    }

    /**
     * The ampeel's discharge reaches what its teeth cannot.
     *
     * <p>
     * Two witnesses, both within reach: one in the water and one held above it. Only the wet one
     * should be hurt, which is the single piece of physics the donors bothered with and the
     * easiest thing to lose in a refactor.
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theDischargeTravelsThroughWaterOnly(GameTestHelper helper)
    {
        flood(helper);
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);

        Ampeel ampeel = helper.spawn(ModEntities.AMPEEL.get(), WET);
        // An ampeel is fifteen metres and fills a box four blocks across; this arena is three.
        // The discharge reaches six blocks whatever size the animal is, so a small one tests the
        // same rule without shouldering the cod out of the water it is supposed to be out of.
        ampeel.setSize(0.25F);
        Cod swimming = helper.spawn(EntityType.COD, new BlockPos(2, 1, 1));
        Cod dry = helper.spawn(EntityType.COD, new BlockPos(1, 2, 1));
        float wetBefore = swimming.getHealth();
        float dryBefore = dry.getHealth();
        ampeel.setTarget(swimming);

        helper.succeedWhen(() ->
        {
            helper.assertTrue(swimming.isDeadOrDying() || swimming.getHealth() < wetBefore, "the discharge never reached the fish beside it");
            helper.assertTrue(!dry.isDeadOrDying() && dry.getHealth() >= dryBefore, "the discharge reached something out of the water");
        });
    }

    /** Looks in the translation arguments, which carry the donor and licence verbatim. */
    private static boolean mentions(List<Component> lines, String wanted)
    {
        for (Component line : lines)
        {
            if (line.getContents() instanceof TranslatableContents translatable)
            {
                for (Object argument : translatable.getArgs())
                {
                    if (wanted.equals(argument))
                    {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean canSpawn(GameTestHelper helper, MobSpawnType reason)
    {
        return Fauna.canSpawn(ModEntities.PEEPER.get(), helper.getLevel(), reason, helper.absolutePos(WET), RandomSource.create(7));
    }

    private static boolean spawnsPeepers(GameTestHelper helper, String biome)
    {
        Biome found = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(ResourceKey.create(Registries.BIOME, Subnautica.id(biome)));
        for (MobSpawnSettings.SpawnerData spawner : found.getMobSettings().getMobs(MobCategory.WATER_AMBIENT).unwrap())
        {
            if (spawner.type == ModEntities.PEEPER.get())
            {
                return true;
            }
        }
        return false;
    }

    /** Fills the template with water, so a fish has somewhere to be. */
    private static void flood(GameTestHelper helper)
    {
        for (int x = 0; x < 3; x++)
        {
            for (int y = 0; y < 3; y++)
            {
                for (int z = 0; z < 3; z++)
                {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }
    }
}
