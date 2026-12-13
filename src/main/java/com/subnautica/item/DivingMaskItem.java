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
 * Deliberately a plain item and not armour. Vanilla's head layer draws a plain item in the head
 * slot from its model's {@code head} display context, the way it draws a carved pumpkin, and
 * {@code models/item/diving_mask.json} swaps in BetterDiving's 3D mask for exactly that context.
 * As armour it would be skipped by the head layer and drawn by nothing. {@link RebreatherItem}
 * says why the rebreather, which does the same thing, is the other way round.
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
