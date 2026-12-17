package com.subnautica.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.subnautica.survival.SurvivalTicker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.world.entity.player.Player;

/** Peaceful difficulty heals separately from food, while the same tick also maintains hunger. */
@Mixin(Player.class)
abstract class PlayerMixin
{
    @WrapWithCondition(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;heal(F)V"))
    private boolean subnautica$canRegenerateInPeaceful(Player player, float amount)
    {
        return !SurvivalTicker.blocksNaturalHealing(player);
    }
}
