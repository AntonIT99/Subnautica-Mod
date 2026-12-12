package com.subnautica.survival;

import com.subnautica.equipment.DiveGear;

import net.minecraft.world.entity.LivingEntity;

/**
 * The tank in a diver's gear slot, wrapped so that spending its air also tells the client.
 *
 * <p>
 * A tank in an armour slot needs none of this: vanilla tracks equipment and sends what changed.
 * A tank in an attachment is only sent when the attachment is <em>set</em>, so a drain written
 * straight onto the stack would leave the client drawing a bar that never moves. Setting the gear
 * again after a change is the sync.
 *
 * <p>
 * The copy in {@link DiveGear#of(java.util.List)} is load-bearing rather than tidiness: the stacks
 * in the attachment are the ones just mutated, so setting them back unchanged would be setting a
 * value equal to the one already there, and a dirty check would be entitled to skip the packet.
 *
 * <p>
 * The cost is one small packet per tick for a diver who is actually breathing from a tank, which
 * is the same bargain {@link OxygenState} already makes for the breath itself, and nothing at all
 * for a diver who is not.
 */
public record GearAirSource(LivingEntity diver, ItemAirSource backing) implements AirSource
{
    @Override
    public int charge()
    {
        return backing.charge();
    }

    @Override
    public int capacity()
    {
        return backing.capacity();
    }

    @Override
    public int drain(int ticks)
    {
        return announce(backing.drain(ticks));
    }

    @Override
    public int refill(int ticks)
    {
        return announce(backing.refill(ticks));
    }

    private int announce(int moved)
    {
        if (moved > 0 && !diver.level().isClientSide())
        {
            DiveGear.set(diver, DiveGear.of(DiveGear.of(diver).items()));
        }
        return moved;
    }
}
