package com.subnautica.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * The rebreather: the second rung of the head ladder, after the {@link DivingMaskItem}.
 *
 * <p>
 * The two do the same thing with a different number and are still two classes, because they are
 * drawn by different vanilla layers and the layer is chosen by the item's class. The rebreather is
 * a GeckoLib model, which only the armour layer can draw; the mask is an item model, which only
 * the head layer can draw, and the head layer skips armour.
 */
public class RebreatherItem extends WornGearItem implements DivingGear
{
    private final int safeDepthBonus;

    public RebreatherItem(Properties properties, int safeDepthBonus)
    {
        super(Type.HELMET, properties, "rebreather");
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
