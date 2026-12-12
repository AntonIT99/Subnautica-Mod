package com.subnautica.block;

import com.subnautica.config.FeatureSettings;
import com.subnautica.world.OceanDimension;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * A gateway is lit with water, where a nether portal is lit with fire.
 *
 * <p>
 * The same gesture, inverted, and it needs no explaining to anyone who has made a nether portal.
 * It also costs the player nothing they would not already have: a bucket of water is the first
 * thing most people carry.
 *
 * <p>
 * This hangs on the interaction rather than on the bucket item so that the water is never
 * actually placed. Pouring into a finished frame fills it with gateway instead, and pouring
 * anywhere else behaves exactly as it always has.
 */
public final class GatewayIgnition
{
    private GatewayIgnition()
    {}

    public static void register(IEventBus bus)
    {
        bus.addListener(GatewayIgnition::onRightClick);
    }

    private static void onRightClick(PlayerInteractEvent.RightClickBlock event)
    {
        Level level = event.getLevel();
        ItemStack held = event.getItemStack();
        if (level.isClientSide() || !held.is(Items.WATER_BUCKET))
        {
            return;
        }
        // The frame is solid, so the opening is the block the player's aim steps into.
        BlockPos opening = event.getPos().relative(event.getFace());
        if (!FeatureSettings.isDimensionEnabled(OceanDimension.OCEAN))
        {
            return;
        }
        GatewayShape.at(level, opening).ifPresent(shape ->
        {
            shape.light(level);
            Player player = event.getEntity();
            if (!player.getAbilities().instabuild)
            {
                player.setItemInHand(event.getHand(), new ItemStack(Items.BUCKET));
            }
            level.playSound(null, opening, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 0.6F);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        });
    }
}
