package com.subnautica.registry;

import com.subnautica.Subnautica;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Status effects. */
public final class ModEffects
{
    public static final DeferredRegister<MobEffect> REGISTER = DeferredRegister.create(Registries.MOB_EFFECT, Subnautica.MOD_ID);

    /**
     * Held by a mesmer's lure.
     *
     * <p>
     * It does nothing on its own, and that is the point: it is how the server tells the client
     * something the client cannot work out for itself. Effects are synced to the player they are
     * on and nothing else has to be sent, so the screen knows to swim without a packet of our
     * own, and the player gets an icon naming what has hold of them.
     *
     * <p>
     * The disorientation itself is vanilla nausea, applied beside this one with its icon and its
     * particles turned off - two icons for one thing would be noise, and this is the one that
     * says what is happening.
     */
    // Held rather than supplied: an effect is applied and asked after through a Holder.
    public static final DeferredHolder<MobEffect, MobEffect> HYPNOSIS = REGISTER.register("hypnosis", () -> new Hypnosis(MobEffectCategory.HARMFUL, 0xC58BD6));

    private ModEffects()
    {}

    /** {@link MobEffect}'s constructor is protected, so a marker effect still needs a class. */
    private static final class Hypnosis extends MobEffect
    {
        private Hypnosis(MobEffectCategory category, int colour)
        {
            super(category, colour);
        }
    }
}
