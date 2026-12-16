package com.subnautica.item;

import com.subnautica.registry.ModDataComponents;
import com.subnautica.registry.ModSounds;
import com.subnautica.sound.GearSounds;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A torch that works underwater. Right-click switches it on; it spends charge while it burns and
 * switches itself off when there is none left.
 *
 * <p>
 * <b>It does not place a light.</b> Minecraft has no moving light source, and the usual
 * workarounds - an invisible light block kept under the player, or a light-emitting entity - write
 * to the world every tick and fight Sodium and Distant Horizons for it. What it does instead is
 * push the water back: while it is lit, {@code UnderwaterRendering} opens the fog out and lifts the
 * colour, so the diver sees further into the dark. That is the thing a torch is actually for down
 * here, it costs nothing in the world, and it behaves the same with shaders, with Sodium alone and
 * with neither, because it goes through the same viewport events P2 already owns.
 *
 * <p>
 * The consequence worth knowing: it lights what <em>you</em> see, not what stands next to you. A
 * second player sees their own water. The day this needs to light a room, it needs a block.
 */
public class FlashlightItem extends PoweredItem
{
    /** Units per tick while lit, so a full lamp is its capacity in ticks of light. */
    public static final int DRAIN_PER_TICK = 1;

    public FlashlightItem(Properties properties, int capacity)
    {
        super(properties, capacity);
    }

    /** Whether this stack is a flashlight that is switched on and has anything left to burn. */
    public static boolean isShining(ItemStack stack)
    {
        return stack.getItem() instanceof FlashlightItem && Boolean.TRUE.equals(stack.get(ModDataComponents.LIT.get())) && charge(stack) > 0;
    }

    /** Whether the entity is carrying a lit one in either hand. */
    public static boolean inHandOf(LivingEntity entity)
    {
        return isShining(entity.getMainHandItem()) || isShining(entity.getOffhandItem());
    }

    public static void setLit(ItemStack stack, boolean lit)
    {
        stack.set(ModDataComponents.LIT.get(), lit);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack held = player.getItemInHand(hand);
        boolean lighting = !isShining(held);
        if (lighting && charge(held) <= 0)
        {
            return InteractionResultHolder.fail(held);
        }
        if (!level.isClientSide())
        {
            setLit(held, lighting);
            if (player instanceof ServerPlayer diver)
            {
                GearSounds.toDiver(diver, ModSounds.SWITCH, 0.5F, lighting ? 1.0F : 0.8F);
            }
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
    }

    /**
     * Burns charge wherever it is carried, not only in a hand.
     *
     * <p>
     * A lamp left on at the bottom of a backpack should still go flat - that is how a player
     * learns to switch it off - and the alternative, draining only while held, would make a
     * flashlight free to leave burning for the whole game.
     */
    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity, int slot, boolean selected)
    {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (level.isClientSide() || !Boolean.TRUE.equals(stack.get(ModDataComponents.LIT.get())))
        {
            return;
        }
        if (drain(stack, DRAIN_PER_TICK) < DRAIN_PER_TICK)
        {
            setLit(stack, false);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
    {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable(isShining(stack) ? "item.subnautica.flashlight.on" : "item.subnautica.flashlight.off").withStyle(ChatFormatting.GRAY));
    }
}
