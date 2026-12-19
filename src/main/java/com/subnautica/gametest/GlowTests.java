package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.entity.AmpeelVariant;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.FaunaVariant;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * That the glow each variant names is there to draw.
 *
 * <p>
 * A missing glow map is passed over in silence, because most skins have none, so a renamed file
 * would put a creature's light out with nothing in the log to say so.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GlowTests
{
    /** The skins Ember lit with a glow map, which are the ones a diver meets in the wild. */
    private static final List<String> EMBER_LIT = List.of("ampeel_ember", "boomerang_ember", "crabsquid_ember", "gasopod_ember", "hoverfish_ember", "lava_larva_ember", "lava_lizard_ember",
        "mesmer_ember", "reefback_leviathan_ember", "reginald_ember", "river_prowler_ember", "sea_dragon_leviathan_ember", "sea_emperor_leviathan_ember", "warper_ember");

    private GlowTests()
    {}

    private static List<FaunaVariant> variants(GameTestHelper helper)
    {
        // Asked of a living creature, since the registry is the one list of species; its variant's enum has the rest.
        return BuiltInRegistries.ENTITY_TYPE.stream().filter(type -> Subnautica.MOD_ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace())).map(type -> type.create(helper.getLevel()))
            .filter(Fauna.class::isInstance).map(creature -> ((Fauna) creature).variant()).filter(Objects::nonNull).flatMap(variant -> Stream.of(variant.getClass().getEnumConstants()))
            .map(FaunaVariant.class::cast).toList();
    }

    private static boolean shipped(String texture)
    {
        return GlowTests.class.getResource("/assets/subnautica/textures/entity/" + texture + ".png") != null;
    }

    /** Ember's glow maps are blended and everyone else's added, which hangs on the donor's name. */
    @GameTest(template = "basin")
    public static void everyEmberVariantIsKnownAsEmbers(GameTestHelper helper)
    {
        List<FaunaVariant> variants = variants(helper);
        helper.assertFalse(variants.isEmpty(), "no variants found, so nothing was checked");
        for (FaunaVariant variant : variants)
        {
            helper.assertTrue(variant.key().startsWith("ember") != variant.glowAdds(), variant.getClass().getSimpleName() + "." + variant.key() + " has its glow drawn another donor's way");
        }
        helper.succeed();
    }

    @GameTest(template = "basin")
    public static void everyGlowNamedIsShipped(GameTestHelper helper)
    {
        for (String skin : EMBER_LIT)
        {
            helper.assertTrue(shipped(skin + "_glowmask"), skin + " has lost its glow map");
        }
        for (FaunaVariant variant : variants(helper))
        {
            for (int age = 0; age < 16; age++)
            {
                for (String glow : variant.glow(age))
                {
                    // The default name is allowed to have no file; one a variant spells out is not.
                    helper.assertTrue(glow.equals(variant.texture() + "_glowmask") || shipped(glow), variant.key() + " names a glow that is not there: " + glow);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "basin")
    public static void theAmpeelsSparksRun(GameTestHelper helper)
    {
        List<String> seen = Stream.of(0, 2, 4, 6, 8).map(age -> AmpeelVariant.EMBER.glow(age).getFirst()).toList();
        helper.assertTrue(seen.stream().distinct().count() == 4 && seen.getFirst().equals(seen.getLast()), "the sparks do not run through four pictures: " + seen);
        helper.succeed();
    }
}
