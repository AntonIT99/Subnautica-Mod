package com.subnautica.item;

import com.subnautica.registry.ModSounds;
import com.subnautica.sound.GearSounds;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The First Aid Kit: Subnautica's whole healing system in one item, and deliberately still the
 * whole of ours.
 *
 * <p>
 * Minecraft heals a player by feeding them and waiting. That works on land, where food is the
 * clock; it does not work on a diver who is bleeding at forty blocks down with a stalker circling,
 * which is the situation this mod spends most of its time in. The kit is the way out of it, and
 * it costs a real fabricator recipe rather than a stack of fish.
 *
 * <p>
 * It is used over a second, like a potion, instead of healing the instant it is right-clicked.
 * That second is the cost: a kit cannot be spent mid-bite, so a diver has to break off first.
 */
public class FirstAidKitItem extends Item
{
    /** Five hearts, which is half a diver and the same share Subnautica's kit restores. */
    private static final float HEALING = 10.0F;
    private static final int USE_TICKS = 24;

    public FirstAidKitItem(Properties properties)
    {
        super(properties.stacksTo(16));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack)
    {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity)
    {
        return USE_TICKS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack held = player.getItemInHand(hand);
        // Nothing to mend is not a failure worth a sound and a spent kit.
        if (player.getHealth() >= player.getMaxHealth())
        {
            return InteractionResultHolder.fail(held);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(held);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user)
    {
        if (!level.isClientSide())
        {
            user.heal(HEALING);
            if (user instanceof ServerPlayer diver)
            {
                GearSounds.toDiver(diver, ModSounds.CHARGE_INSERT, 0.6F, 1.1F);
                if (!diver.getAbilities().instabuild)
                {
                    stack.shrink(1);
                }
            }
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
    {
        tooltip.add(Component.translatable("item.subnautica.first_aid_kit.heals", (int) (HEALING / 2.0F)).withStyle(ChatFormatting.RED));
    }
}
