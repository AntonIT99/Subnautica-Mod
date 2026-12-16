package com.subnautica.registry;

import com.subnautica.Subnautica;
import com.subnautica.world.feature.FloraConfiguration;
import com.subnautica.world.feature.LandFloraFeature;
import com.subnautica.world.feature.LavaVentFeature;
import com.subnautica.world.feature.OutcropPatchFeature;
import com.subnautica.world.feature.SeafloorFloraFeature;
import com.subnautica.world.feature.VentConfiguration;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;

import java.util.function.Supplier;

/** Worldgen features. What they place and where is data; this is only the code behind the type. */
public final class ModFeatures
{
    public static final DeferredRegister<Feature<?>> REGISTER = DeferredRegister.create(Registries.FEATURE, Subnautica.MOD_ID);

    public static final Supplier<Feature<SimpleBlockConfiguration>> OUTCROP_PATCH = REGISTER.register("outcrop_patch", OutcropPatchFeature::new);

    public static final Supplier<Feature<FloraConfiguration>> SEAFLOOR_FLORA = REGISTER.register("seafloor_flora", SeafloorFloraFeature::new);

    public static final Supplier<Feature<FloraConfiguration>> LAND_FLORA = REGISTER.register("land_flora", LandFloraFeature::new);

    public static final Supplier<Feature<VentConfiguration>> LAVA_VENT = REGISTER.register("lava_vent", LavaVentFeature::new);

    private ModFeatures()
    {}
}
