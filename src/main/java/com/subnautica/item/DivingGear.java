package com.subnautica.item;

import com.subnautica.equipment.DiveGear;
import com.subnautica.survival.SurvivalTuning;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Worn equipment that lets a diver go deeper before the water starts costing extra air.
 *
 * <p>
 * An interface rather than a list of item ids, for the same reason {@link AirSource} is one: P5
 * adds tiers, P9 adds suits, and a loop that knows their names has to be edited every time. The
 * survival loop asks what a player is wearing and adds up what it finds.
 *
 * <p>
 * The bonus moves the safe depth in {@link SurvivalTuning#drainPerTick}, which is the depth below
 * which every band costs another unit of air per second. It does not make a diver breathe less; it
 * makes the deep stop punishing them sooner, which is what a mask or a suit is for.
 */
public interface DivingGear
{
    /** Extra blocks of safe depth this piece grants while worn. */
    int safeDepthBonus(ItemStack stack);

    /**
     * What an entity's worn gear adds up to.
     *
     * <p>
     * Every slot, because where a piece is worn is the item's business and not the loop's: a
     * mask on the head and a suit on the body should both count, and a tank in the chest slot that
     * grants no depth simply contributes nothing.
     */
    static int bonusFor(LivingEntity entity)
    {
        int bonus = 0;
        for (EquipmentSlot slot : EquipmentSlot.values())
        {
            bonus += contribution(entity.getItemBySlot(slot));
        }
        // And the slots Minecraft does not have. A tank grants no depth and a compass grants none
        // either, but the question is asked of the gear screen rather than of a list of items that
        // might, which is what lets a chip grant one without this method changing.
        for (ItemStack equipped : DiveGear.of(entity).items())
        {
            bonus += contribution(equipped);
        }
        return bonus;
    }

    private static int contribution(ItemStack stack)
    {
        return stack.getItem() instanceof DivingGear gear ? gear.safeDepthBonus(stack) : 0;
    }
}
