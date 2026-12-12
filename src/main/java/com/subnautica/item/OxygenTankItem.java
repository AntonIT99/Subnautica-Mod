package com.subnautica.item;

import com.subnautica.Subnautica;
import com.subnautica.registry.ModDataComponents;
import com.subnautica.registry.ModSounds;
import com.subnautica.sound.GearSounds;
import com.subnautica.survival.TankHandoff;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A tank of breathing air. Its charge lives on the individual item, so it follows the tank through
 * chests, trades and deaths rather than belonging to whoever last wore it.
 *
 * <p>
 * It supplies air while worn in the chest slot. That is the one rule in P1: a single worn tank,
 * visible in the inventory screen, no new slot machinery. P5 owns where diving gear finally sits
 * and how a player designates a spare, and it extends the slot list in
 * {@link com.subnautica.survival.AirSources} rather than this class.
 */
public class OxygenTankItem extends Item
{
    private final int capacity;
    private final double drag;

    /**
     * @param drag
     *            share of movement speed the tank costs while worn, 0 for none. Subnautica's big
     *            tanks slow the diver down, and that trade is what keeps the small one worth
     *            wearing and the Lightweight tier worth the materials it costs to avoid it.
     */
    public OxygenTankItem(Properties properties, String id, int capacity, double drag)
    {
        super(properties.stacksTo(1)
            .attributes(drag <= 0.0
                ? ItemAttributeModifiers.EMPTY
                : ItemAttributeModifiers.builder()
                    .add(Attributes.MOVEMENT_SPEED, new AttributeModifier(Subnautica.id("tank_" + id), -drag, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), EquipmentSlotGroup.CHEST).build()));
        this.capacity = capacity;
        this.drag = drag;
    }

    /** Air this tank holds when full, in ticks of surface breathing. */
    public int capacity()
    {
        return capacity;
    }

    /**
     * Share of movement speed this tank costs while worn.
     *
     * <p>
     * Declared as an attribute modifier for the chest slot, which covers a tank worn the old way.
     * A tank in the gear screen is not in an armour slot, so nothing vanilla applies it there and
     * {@link com.subnautica.equipment.EquipmentTicker} reads this and applies it by hand. One
     * number, two routes to the same effect.
     */
    public double drag()
    {
        return drag;
    }

    public static int charge(ItemStack stack)
    {
        return stack.getOrDefault(ModDataComponents.OXYGEN_CHARGE.get(), 0);
    }

    public static void setCharge(ItemStack stack, int charge)
    {
        stack.set(ModDataComponents.OXYGEN_CHARGE.get(), Math.max(0, charge));
    }

    /**
     * Lets the tank be worn in the chest slot. Overriding this is how a non-armour item becomes
     * equippable; reading the slot back goes through {@code LivingEntity#getEquipmentSlotForItem}.
     */
    @Override
    public EquipmentSlot getEquipmentSlot(ItemStack stack)
    {
        return EquipmentSlot.CHEST;
    }

    /**
     * Right-click wears the tank; sneak-right-click marks it as the spare to reach for next.
     *
     * <p>
     * Both are the player acting on an item they are holding, so neither is gated: only the
     * automatic swap in {@link com.subnautica.survival.TankHandoff} is a rule, and a diver can
     * always change tanks by hand. Wearing it this way exists because the alternative at forty
     * blocks down is opening the inventory screen with no air left.
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown())
        {
            if (!level.isClientSide())
            {
                boolean marked = TankHandoff.toggleMark(held);
                player.displayClientMessage(Component.translatable(marked ? "item.subnautica.oxygen_tank.marked" : "item.subnautica.oxygen_tank.unmarked"), true);
            }
            return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
        }

        ItemStack worn = player.getItemBySlot(EquipmentSlot.CHEST);
        // Chest armour is not ours to take off: a player who wants the tank there can remove the
        // chestplate themselves, and having a click silently unequip armour would be a trap.
        if (!worn.isEmpty() && !(worn.getItem() instanceof OxygenTankItem))
        {
            return InteractionResultHolder.pass(held);
        }
        if (!level.isClientSide())
        {
            player.setItemSlot(EquipmentSlot.CHEST, held);
            player.setItemInHand(hand, worn);
            if (player instanceof ServerPlayer diver)
            {
                GearSounds.toDiver(diver, ModSounds.GEAR_EQUIP, 0.6F, 1.0F);
            }
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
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
        return 0x3FC1FF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
    {
        tooltip.add(Component.translatable("item.subnautica.oxygen_tank.charge", charge(stack) / 20, capacity / 20).withStyle(ChatFormatting.AQUA));
        if (drag > 0.0)
        {
            tooltip.add(Component.translatable("item.subnautica.oxygen_tank.drag", Math.round(drag * 100)).withStyle(ChatFormatting.RED));
        }
        if (TankHandoff.isMarkedAsSpare(stack))
        {
            tooltip.add(Component.translatable("item.subnautica.oxygen_tank.spare").withStyle(ChatFormatting.GOLD));
        }
    }
}
