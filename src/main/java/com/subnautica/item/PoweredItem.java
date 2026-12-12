package com.subnautica.item;

import com.subnautica.registry.ModDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * An item that holds a charge: a battery, or a tool that runs off one.
 *
 * <p>
 * The charge lives in a component on the individual stack, like a tank's air, so it travels with
 * the item through chests, trades and deaths rather than belonging to whoever last held it. Two
 * batteries in one inventory keep their own levels.
 *
 * <p>
 * One class for sources and consumers alike, because the difference between them is which
 * direction the number moves. Both have to show it, and a player who cannot see how much is left in
 * a tool is a player who finds out at the worst moment.
 */
public abstract class PoweredItem extends Item
{
    private static final int BAR_COLOUR = 0xFFD98A;

    private final int capacity;

    protected PoweredItem(Properties properties, int capacity)
    {
        super(properties.stacksTo(1));
        this.capacity = capacity;
    }

    /** Full charge, in units. One unit is one tick of a tool running flat out. */
    public int capacity()
    {
        return capacity;
    }

    /**
     * Charge left on this stack.
     *
     * <p>
     * An absent component means full, not empty: the component records what has been
     * <em>spent</em>, and nothing has been. Without this a freshly fabricated battery would come
     * out flat and a new seaglide would look broken, which is a poor reward for building one. The
     * alternative, a default component on the item, would make every item's construction depend on
     * the component registry having been filled first, and that is a boot order worth not betting
     * on.
     */
    public static int charge(ItemStack stack)
    {
        int full = stack.getItem() instanceof PoweredItem powered ? powered.capacity() : 0;
        return stack.getOrDefault(ModDataComponents.CHARGE.get(), full);
    }

    public static void setCharge(ItemStack stack, int charge)
    {
        stack.set(ModDataComponents.CHARGE.get(), Math.max(0, charge));
    }

    /** Takes up to {@code units} out and returns what was actually there. */
    public int drain(ItemStack stack, int units)
    {
        int taken = Math.clamp(units, 0, charge(stack));
        if (taken > 0)
        {
            setCharge(stack, charge(stack) - taken);
        }
        return taken;
    }

    /**
     * Puts up to {@code units} in and returns what fitted.
     *
     * <p>
     * The room left is floored at zero rather than passed to {@code clamp} as it comes. Nothing
     * stops a stack from carrying a charge above this item's capacity - a command can write the
     * component, and an item whose capacity is lowered later would leave one behind - and
     * {@code Math.clamp} throws when its upper bound is below its lower one. The same guard is
     * in {@code AirSource.space()} for the same reason.
     */
    public int recharge(ItemStack stack, int units)
    {
        int added = Math.clamp(units, 0, Math.max(0, capacity - charge(stack)));
        if (added > 0)
        {
            setCharge(stack, charge(stack) + added);
        }
        return added;
    }

    @Override
    public boolean isBarVisible(ItemStack stack)
    {
        return charge(stack) < capacity;
    }

    @Override
    public int getBarWidth(ItemStack stack)
    {
        return Math.round(13.0F * charge(stack) / capacity);
    }

    @Override
    public int getBarColor(ItemStack stack)
    {
        return BAR_COLOUR;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
    {
        tooltip.add(Component.translatable("item.subnautica.powered.charge", charge(stack), capacity).withStyle(ChatFormatting.GOLD));
    }
}
