package com.subnautica.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A mask worn on the head that pushes the safe depth down.
 *
 * <p>
 * One class for the whole line: the mask and the rebreather differ by a number, not by
 * behaviour, and a second class per tier would be two places to fix the same bug. The tiers are
 * registered with their own bonuses in {@link com.subnautica.registry.ModItems}.
 */
public class DivingMaskItem extends Item implements DivingGear
{
    private final int safeDepthBonus;

    public DivingMaskItem(Properties properties, int safeDepthBonus)
    {
        super(properties.stacksTo(1));
        this.safeDepthBonus = safeDepthBonus;
    }

    @Override
    public int safeDepthBonus(ItemStack stack)
    {
        return safeDepthBonus;
    }

    /** Worn on the head, which is also where a player expects to put it. */
    @Override
    public EquipmentSlot getEquipmentSlot(ItemStack stack)
    {
        return EquipmentSlot.HEAD;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
    {
        tooltip.add(Component.translatable("item.subnautica.diving_gear.depth", safeDepthBonus).withStyle(ChatFormatting.AQUA));
    }
}
