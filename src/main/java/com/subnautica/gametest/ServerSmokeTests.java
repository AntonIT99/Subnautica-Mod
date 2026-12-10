package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.world.Depths;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;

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
}
