package com.subnautica.survival;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * How much Respiration a player is wearing.
 *
 * <p>
 * One line of lookup, in one place, because three callers need the same answer and must not
 * disagree: the survival loop computing capacity on the server, the HUD drawing the bar on the
 * client, and the test bridge reporting what both of them saw. A second copy of this would be a
 * bug that only shows up as a bar that does not match the air.
 */
public final class Respiration
{
    private Respiration()
    {}

    public static int level(Player player)
    {
        return EnchantmentHelper.getEnchantmentLevel(player.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.RESPIRATION), player);
    }
}
