package com.subnautica.registry;

import com.subnautica.Subnautica;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.Peeper;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.function.Supplier;

/** This mod's creatures. Where each one lives is data; this is the type and the rules to spawn it. */
public final class ModEntities
{
    public static final DeferredRegister<EntityType<?>> REGISTER = DeferredRegister.create(Registries.ENTITY_TYPE, Subnautica.MOD_ID);

    public static final Supplier<EntityType<Peeper>> PEEPER = REGISTER.register("peeper",
        () -> EntityType.Builder.of(Peeper::new, MobCategory.WATER_AMBIENT).sized(0.6F, 0.4F).clientTrackingRange(4).build("peeper"));

    private ModEntities()
    {}

    public static void registerAttributes(EntityAttributeCreationEvent event)
    {
        event.put(PEEPER.get(), Peeper.attributes().build());
    }

    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event)
    {
        // REPLACE rather than AND: Fauna#canSpawn is the whole rule, feature switch included, and
        // a second opinion from a vanilla default would quietly reintroduce spawning we gated.
        event.register(PEEPER.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
