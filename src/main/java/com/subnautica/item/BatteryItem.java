package com.subnautica.item;

/**
 * A charge in a box. It does nothing by itself; it is what a tool is built around, and until P9
 * gives vehicles somewhere to put one, a battery is spent by being built into something.
 */
public class BatteryItem extends PoweredItem
{
    public BatteryItem(Properties properties, int capacity)
    {
        super(properties, capacity);
    }
}
