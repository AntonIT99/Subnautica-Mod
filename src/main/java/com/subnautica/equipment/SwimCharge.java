package com.subnautica.equipment;

import com.subnautica.item.FinsItem;
import com.subnautica.item.PoweredItem;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Swim Charge Fins: swimming turns the kick into charge for whatever is in the diver's hands.
 *
 * <p>
 * The arithmetic is here rather than in the ticker for the same reason {@link
 * com.subnautica.item.Propulsion} is its own class: it is the part worth testing, and it can be
 * tested without a player, a level or a tick. Fins that charge a tool that is already full, or
 * that charge while standing still, are a bug in these few lines and not in the event plumbing.
 *
 * <p>
 * Charging only while <em>moving</em> is the whole fiction: a diver floating in place is not
 * turning a turbine. The threshold is deliberately low, because a diver drifting with a current is
 * still kicking.
 */
public final class SwimCharge
{
    /** Units added per tick of swimming. Twenty a second, so a flat battery fills in five. */
    public static final int UNITS_PER_TICK = 1;

    /** Below this speed a diver counts as holding station rather than swimming. */
    public static final double MOVING_THRESHOLD = 0.03;

    private SwimCharge()
    {}

    /**
     * Whether this diver's fins are turning right now: the right fins, in the water, moving.
     */
    public static boolean isGenerating(LivingEntity diver)
    {
        ItemStack worn = diver.getItemBySlot(EquipmentSlot.FEET);
        return worn.getItem() instanceof FinsItem fins && fins.chargesTools() && diver.isInWater()
            && diver.getDeltaMovement().horizontalDistanceSqr() + diver.getDeltaMovement().y * diver.getDeltaMovement().y > MOVING_THRESHOLD * MOVING_THRESHOLD;
    }

    /**
     * Puts one tick of charge into a stack, and says how much went in.
     *
     * <p>
     * Zero means there was nothing to charge or nowhere to put it, which the caller uses to decide
     * whether anything happened at all - a full tool and an empty hand should be equally silent.
     */
    public static int charge(ItemStack stack)
    {
        return stack.getItem() instanceof PoweredItem powered ? powered.recharge(stack, UNITS_PER_TICK) : 0;
    }
}
