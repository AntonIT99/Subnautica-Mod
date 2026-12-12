package com.subnautica.item;

import com.subnautica.equipment.DiveGear;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.Predicate;

/**
 * A chip: a device a diver slots in and then forgets about, which changes what they can see rather
 * than what they can do.
 *
 * <p>
 * Subnautica's chips are the only equipment in the game with no model in the world and no button
 * to press - the Compass draws a heading, the Scanner Room chip paints resources on the HUD, and
 * neither is ever held. That is why they needed a slot of their own before any of them could
 * exist here: a chip in a hand is a chip doing nothing.
 *
 * <p>
 * What a chip does is asked of it as a question rather than read off its id, so the HUD layer that
 * draws a heading never learns the name of the item that asked for one.
 */
public class ChipItem extends Item
{
    private final boolean showsHeading;

    public ChipItem(Properties properties, boolean showsHeading)
    {
        super(properties.stacksTo(1));
        this.showsHeading = showsHeading;
    }

    /** Whether this chip puts a compass tape on the screen. */
    public boolean showsHeading()
    {
        return showsHeading;
    }

    /**
     * Whether a diver has a chip installed that answers yes to {@code wanted}.
     *
     * <p>
     * Both chip slots are asked, because which one a player put it in is their business. Carrying
     * one in the inventory is not installing it: the slot is the whole point of the chip.
     */
    public static boolean installed(LivingEntity diver, Predicate<ChipItem> wanted)
    {
        DiveGear gear = DiveGear.of(diver);
        for (int slot : new int[]{DiveGear.CHIP_ONE, DiveGear.CHIP_TWO})
        {
            if (gear.get(slot).getItem() instanceof ChipItem chip && wanted.test(chip))
            {
                return true;
            }
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
    {
        tooltip.add(Component.translatable("item.subnautica.chip.slot").withStyle(ChatFormatting.DARK_AQUA));
        if (showsHeading)
        {
            tooltip.add(Component.translatable("item.subnautica.compass.heading").withStyle(ChatFormatting.AQUA));
        }
    }
}
