package com.subnautica.registry;

import com.subnautica.Subnautica;
import com.subnautica.world.feature.CaveScanPlacement;
import com.subnautica.world.feature.FloraConfiguration;
import com.subnautica.world.feature.GiantCoralTubesFeature;
import com.subnautica.world.feature.GiantCoveTreeFeature;
import com.subnautica.world.feature.HangingFloraFeature;
import com.subnautica.world.feature.LandFloraFeature;
import com.subnautica.world.feature.LavaVentFeature;
import com.subnautica.world.feature.OutcropPatchFeature;
import com.subnautica.world.feature.SeafloorFloraFeature;
import com.subnautica.world.feature.TreeMushroomFeature;
import com.subnautica.world.feature.VentConfiguration;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

import java.util.function.Supplier;

/** Worldgen features. What they place and where is data; this is only the code behind the type. */
public final class ModFeatures
{
    public static final DeferredRegister<Feature<?>> REGISTER = DeferredRegister.create(Registries.FEATURE, Subnautica.MOD_ID);

    public static final Supplier<Feature<SimpleBlockConfiguration>> OUTCROP_PATCH = REGISTER.register("outcrop_patch", OutcropPatchFeature::new);

    public static final Supplier<Feature<FloraConfiguration>> SEAFLOOR_FLORA = REGISTER.register("seafloor_flora", SeafloorFloraFeature::new);

    public static final Supplier<Feature<FloraConfiguration>> LAND_FLORA = REGISTER.register("land_flora", LandFloraFeature::new);

    public static final Supplier<Feature<FloraConfiguration>> HANGING_FLORA = REGISTER.register("hanging_flora", HangingFloraFeature::new);

    public static final Supplier<Feature<NoneFeatureConfiguration>> TREE_MUSHROOM = REGISTER.register("tree_mushroom", TreeMushroomFeature::new);

    public static final Supplier<Feature<NoneFeatureConfiguration>> GIANT_CORAL_TUBES = REGISTER.register("giant_coral_tubes", GiantCoralTubesFeature::new);

    public static final Supplier<Feature<NoneFeatureConfiguration>> GIANT_COVE_TREE = REGISTER.register("giant_cove_tree", GiantCoveTreeFeature::new);

    public static final Supplier<Feature<VentConfiguration>> LAVA_VENT = REGISTER.register("lava_vent", LavaVentFeature::new);

    public static final DeferredRegister<PlacementModifierType<?>> PLACEMENTS = DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, Subnautica.MOD_ID);

    public static final Supplier<PlacementModifierType<CaveScanPlacement>> CAVE_SCAN = PLACEMENTS.register("cave_scan", () -> () -> CaveScanPlacement.CODEC);

    private ModFeatures()
    {}
}
