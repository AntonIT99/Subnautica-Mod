package com.subnautica.item;

import com.subnautica.registry.ModSounds;
import com.subnautica.sound.GearSounds;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Inflate it and it drags you to the surface.
 *
 * <p>
 * The one piece of gear that answers the question every diver asks at the worst moment - "how
 * fast can I get up from here" - and the reason it exists in Subnautica at all. It costs nothing
 * but a cooldown, because a diver who is out of air and out of charge still has to have a way up.
 *
 * <p>
 * Like the seaglide, the push is decided on the server and announced to the client with
 * {@code hurtMarked}; the client never moves itself. Unlike the seaglide, the lift is a single
 * shove rather than a held thrust, which is why it reuses {@link Propulsion#thrust} with straight
 * up as the direction instead of the view: an air bladder does not steer.
 */
public class AirBladderItem extends Item
{
    private static final double LIFT = 0.42;
    private static final double TOP_SPEED = 0.62;
    private static final int COOLDOWN_TICKS = 40;

    public AirBladderItem(Properties properties)
    {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack held = player.getItemInHand(hand);
        // Out of water it is a bag of air, and a player who could shove themselves skyward with it
        // would have a free elytra launch.
        if (!player.isInWater())
        {
            return InteractionResultHolder.fail(held);
        }
        if (!level.isClientSide())
        {
            player.setDeltaMovement(Propulsion.thrust(player.getDeltaMovement(), new Vec3(0.0, 1.0, 0.0), LIFT, TOP_SPEED));
            player.hurtMarked = true;
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            if (player instanceof ServerPlayer diver)
            {
                GearSounds.toDiver(diver, ModSounds.CHARGE_INSERT, 0.6F, 1.4F);
            }
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
    {
        tooltip.add(Component.translatable("item.subnautica.air_bladder.use").withStyle(ChatFormatting.AQUA));
    }
}
