package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.item.OxygenTankItem;
import com.subnautica.registry.ModCreativeTabs;
import com.subnautica.registry.ModItems;
import com.subnautica.survival.OxygenState;
import com.subnautica.survival.SurvivalDamageTypes;
import com.subnautica.world.Depths;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The dedicated-server smoke check, run by {@code ./gradlew runGameTestServer}.
 *
 * <p>
 * It is a GameTest rather than a unit test because the things worth checking only exist on a
 * running dedicated server: the mod list after FML resolved a required dependency, the registries
 * after they froze, and a server config loaded from a real world folder. A unit test can reach
 * none of those, and a client run would not prove the jar loads without a client.
 *
 * <p>
 * This class lives in {@code src/main} because FML finds game tests by scanning the mod's own
 * classes for {@link GameTestHolder}. It is inert in production: NeoForge only registers game
 * tests outside a production environment.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ServerSmokeTests
{
    private ServerSmokeTests()
    {}

    /**
     * Boots with the defaults and checks the three things P0 settled: GeckoLib is really required,
     * the registries carry our entries, and a dimension that is not ours does nothing it was not
     * asked to do.
     */
    @GameTest(template = "empty")
    public static void modLoadsWithDefaults(GameTestHelper helper)
    {
        // GeckoLib is a required dependency, not an optional integration, so a server reaching
        // this point without it means the mods folder install in build.gradle stopped working.
        helper.assertTrue(ModList.get().isLoaded("geckolib"), "GeckoLib is a required dependency but is not loaded");

        helper.assertTrue(BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(Subnautica.id("main")), "the creative tab is missing, so the deferred registers did not run");

        ServerLevel level = helper.getLevel();
        helper.assertFalse(FeatureSettings.isModDimension(level.dimension()), "the GameTest server should run outside our own dimensions");

        // Invariant 6: a dimension that is not ours stays as it was until it is opted in. If the
        // server config failed to load, these read their defaults and still have to be false.
        for (Feature feature : Feature.values())
        {
            helper.assertFalse(FeatureSettings.isEnabled(feature, level.dimension()), "feature " + feature.key() + " is on by default outside our dimensions");
        }

        // Depth is measured from the dimension's own sea level, which only the server can answer.
        int seaLevel = Depths.seaLevel(level);
        helper.assertValueEqual(Depths.below(level, seaLevel), 0.0, "depth at sea level");
        helper.assertValueEqual(Depths.below(level, seaLevel - Depths.BLOCKS_PER_ATMOSPHERE), (double) Depths.BLOCKS_PER_ATMOSPHERE, "depth one atmosphere below sea level");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void spawnEggsAppearInBothCreativeTabs(GameTestHelper helper)
    {
        ServerLevel level = helper.getLevel();
        CreativeModeTabs.tryRebuildTabContents(level.enabledFeatures(), false, level.registryAccess());
        CreativeModeTab vanilla = BuiltInRegistries.CREATIVE_MODE_TAB.get(CreativeModeTabs.SPAWN_EGGS);
        List<? extends Item> eggs = ModItems.REGISTER.getEntries().stream().map(DeferredHolder::get).filter(SpawnEggItem.class::isInstance).toList();
        for (CreativeModeTab tab : List.of(vanilla, ModCreativeTabs.MAIN.get()))
        {
            Set<Item> displayed = tab.getDisplayItems().stream().map(ItemStack::getItem).collect(Collectors.toSet());
            helper.assertTrue(displayed.containsAll(eggs), tab.getDisplayName().getString() + " is missing Subnautica spawn eggs");
        }
        helper.succeed();
    }

    /**
     * The P1 survival pieces as the server sees them: datapack damage types that actually parse,
     * a tank whose charge survives a round trip through its item component, and an oxygen
     * attachment whose "full lung" default turns into the configured capacity.
     *
     * <p>
     * None of this needs a diving player, which is the point: the rules themselves are unit
     * tested, so what is left to check here is the wiring that only exists in a loaded world.
     */
    @GameTest(template = "empty")
    public static void survivalContentLoads(GameTestHelper helper)
    {
        ServerLevel level = helper.getLevel();

        // Resolving these proves data/subnautica/damage_type parsed and reached the registry. A
        // typo there would otherwise surface as a crash the first time a diver ran out of air.
        helper.assertTrue(SurvivalDamageTypes.source(level, SurvivalDamageTypes.SUFFOCATION).type() != null, "the suffocation damage type is missing");
        helper.assertTrue(SurvivalDamageTypes.source(level, SurvivalDamageTypes.PRESSURE).type() != null, "the pressure damage type is missing");

        helper.assertTrue(BuiltInRegistries.ITEM.containsKey(Subnautica.id("oxygen_tank")), "the oxygen tank is not registered");

        ItemStack tank = ModItems.OXYGEN_TANK.toStack();
        helper.assertValueEqual(OxygenTankItem.charge(tank), 0, "a fresh tank's charge");
        OxygenTankItem.setCharge(tank, 240);
        helper.assertValueEqual(OxygenTankItem.charge(tank), 240, "a filled tank's charge");

        int capacity = SubnauticaConfig.survivalTuning().capacity(0);
        helper.assertValueEqual(OxygenState.FULL.breath(capacity), (float) capacity, "a player who has never dived starts with a full lung");

        helper.succeed();
    }
}
