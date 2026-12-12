package com.subnautica.item;

import com.subnautica.registry.ModSounds;
import com.subnautica.sound.GearSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * A handheld propeller. Hold use underwater and it pulls you where you are looking, until the
 * charge runs out.
 *
 * <p>
 * The push is decided on the server and sent to the client, not predicted locally. Player motion
 * in Minecraft is normally the client's to decide, which is why this sets {@code hurtMarked}: that
 * is what makes the server tell the client what its velocity now is, the same way a knockback does.
 * The roadmap asks for server-authoritative movement because the alternative — a client that moves
 * itself and reports back — is a client that can move itself for free, in any direction, forever.
 */
public class SeaglideItem extends PoweredItem
{
    /** Units of charge per tick, so a full glide runs for its capacity in ticks. */
    private static final int DRAIN_PER_TICK = 1;
    private static final double THRUST = 0.045;
    private static final double TOP_SPEED = 0.52;
    private static final int MOTOR_PERIOD_TICKS = 24;

    public SeaglideItem(Properties properties, int capacity)
    {
        super(properties, capacity);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack)
    {
        return UseAnim.BOW;
    }

    /** Long enough that holding use is never interrupted by the item giving up on its own. */
    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity)
    {
        return 72000;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack held = player.getItemInHand(hand);
        if (charge(held) < DRAIN_PER_TICK)
        {
            return InteractionResultHolder.fail(held);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(held);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remainingTicks)
    {
        // A propeller out of water is a noise, not a vehicle; and the client is told the result
        // rather than asked for it, so the whole decision happens here.
        if (level.isClientSide() || !user.isInWater())
        {
            return;
        }
        if (!propel(user, stack))
        {
            user.stopUsingItem();
        }
    }

    /**
     * Spends one tick of charge and pushes the user along their view.
     *
     * @return whether there was any charge left to spend
     */
    public boolean propel(LivingEntity user, ItemStack stack)
    {
        if (drain(stack, DRAIN_PER_TICK) < DRAIN_PER_TICK)
        {
            return false;
        }
        user.setDeltaMovement(Propulsion.thrust(user.getDeltaMovement(), user.getLookAngle(), THRUST, TOP_SPEED));
        // Without this the server's decision never reaches the client, which keeps swimming by its
        // own reckoning and snaps back when the two disagree.
        user.hurtMarked = true;
        // The donor's motor is a stereo recording, so it is sent to the diver rather than played
        // into the level; GearSounds says why that is not a shortcut. Re-triggered just inside the
        // clip's own length, which is what makes a held trigger sound continuous.
        if (user instanceof ServerPlayer player && player.tickCount % MOTOR_PERIOD_TICKS == 0)
        {
            GearSounds.toDiver(player, ModSounds.SEAGLIDE_LOOP, 0.45F, 1.0F);
        }
        return true;
    }
}
