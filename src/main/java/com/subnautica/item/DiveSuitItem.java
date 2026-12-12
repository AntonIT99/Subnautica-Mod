package com.subnautica.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A dive suit: armour that is also diving gear.
 *
 * <p>
 * It sits in the legs slot, and that is a compromise rather than a design. Subnautica gives the
 * diver a body slot and a separate tank slot; Minecraft's chest slot can hold one of the two, and
 * the tank was there first because the survival loop breathes from it. {@code docs/equipment.md}
 * S2 records the trade and S7 the gear screen that ends it - when that lands, this moves to the
 * body slot and nothing else about the item changes.
 *
 * <p>
 * The depth bonus is smaller than a mask's on purpose. A suit is protection first; stacking a
 * second large bonus on it would make the mask line pointless, and the ladder is meant to be
 * climbed rung by rung rather than skipped by wearing the last thing you crafted.
 */
public class DiveSuitItem extends ArmorItem implements DivingGear
{
    private final int safeDepthBonus;

    public DiveSuitItem(Holder<ArmorMaterial> material, Type type, Properties properties, int safeDepthBonus)
    {
        super(material, type, properties);
        this.safeDepthBonus = safeDepthBonus;
    }

    @Override
    public int safeDepthBonus(ItemStack stack)
    {
        return safeDepthBonus;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
    {
        tooltip.add(Component.translatable("item.subnautica.diving_gear.depth", safeDepthBonus).withStyle(ChatFormatting.AQUA));
    }
}
