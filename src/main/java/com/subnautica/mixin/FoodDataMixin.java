package com.subnautica.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.subnautica.survival.SurvivalTicker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;

/** Gates food-based regeneration at its source because the shared healing event has no cause. */
@Mixin(FoodData.class)
abstract class FoodDataMixin
{
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean subnautica$canRegenerateFromFood(boolean enabled, Player player)
    {
        return enabled && !SurvivalTicker.blocksNaturalHealing(player);
    }
}
