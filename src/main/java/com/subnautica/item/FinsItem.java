package com.subnautica.item;

import com.subnautica.Subnautica;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.List;

/**
 * Fins. Worn on the feet, and the only thing in the mod that makes a diver faster by swimming
 * rather than by being pushed.
 *
 * <p>
 * The speed is an attribute, not a tick of code: {@code WATER_MOVEMENT_EFFICIENCY} is the
 * attribute vanilla's own Depth Strider moves, and it is read inside {@code LivingEntity#travel}
 * where the water drag is decided. Doing it this way means the fins work in every situation
 * vanilla already handles - sprint-swimming, currents, a mob wearing them - and that a second
 * pair cannot stack into a flying diver, because the slot holds one pair.
 *
 * <p>
 * Note that vanilla halves the effect while the wearer is off the ground, which is most of a dive.
 * The numbers here are chosen against that halving, not against the raw value, so Ultra Glide Fins
 * are worth roughly a third more speed in open water rather than the 45 % the attribute says.
 */
public class FinsItem extends Item
{
    /** One id per tier, because two modifiers sharing an id silently replace each other. */
    private final double efficiency;
    private final boolean chargesTools;

    public FinsItem(Properties properties, String id, double efficiency, boolean chargesTools)
    {
        super(properties.stacksTo(1).attributes(ItemAttributeModifiers.builder()
            .add(Attributes.WATER_MOVEMENT_EFFICIENCY, new AttributeModifier(Subnautica.id("fins_" + id), efficiency, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET).build()));
        this.efficiency = efficiency;
        this.chargesTools = chargesTools;
    }

    /** Worn on the feet, which is also where a player tries to put them first. */
    @Override
    public EquipmentSlot getEquipmentSlot(ItemStack stack)
    {
        return EquipmentSlot.FEET;
    }

    /**
     * Whether this pair feeds the tool in the diver's hand while they swim.
     *
     * <p>
     * Asked rather than instanceof-ed, so the day a second charging piece exists it answers the
     * same question. {@link com.subnautica.equipment.EquipmentTicker} does the charging.
     */
    public boolean chargesTools()
    {
        return chargesTools;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
    {
        tooltip.add(Component.translatable("item.subnautica.fins.speed", Math.round(efficiency * 100)).withStyle(ChatFormatting.AQUA));
        if (chargesTools)
        {
            tooltip.add(Component.translatable("item.subnautica.fins.charges").withStyle(ChatFormatting.GOLD));
        }
    }
}
