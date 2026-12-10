package com.subnautica.survival;

import com.subnautica.Subnautica;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;

/**
 * The ways this mod's survival rules can kill a player. Both are datapack damage types, defined in
 * {@code data/subnautica/damage_type}, so each carries its own death message instead of being
 * reported as generic drowning: a player who ran out of tank air and one who was crushed at depth
 * learn different things from the death screen.
 */
public final class SurvivalDamageTypes
{
    /** Out of air, with both lungs and tank empty. One drowning path, as P1 requires. */
    public static final ResourceKey<DamageType> SUFFOCATION = ResourceKey.create(Registries.DAMAGE_TYPE, Subnautica.id("suffocation"));

    /** Ambient pressure below the depth a player's body can take. */
    public static final ResourceKey<DamageType> PRESSURE = ResourceKey.create(Registries.DAMAGE_TYPE, Subnautica.id("pressure"));

    private SurvivalDamageTypes()
    {}

    /**
     * Builds a damage source for one of the keys above. One method rather than one per key: the
     * keys are the vocabulary, and a wrapper per key would only differ in capitalization from the
     * constant it wraps.
     */
    public static DamageSource source(ServerLevel level, ResourceKey<DamageType> type)
    {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type));
    }
}
