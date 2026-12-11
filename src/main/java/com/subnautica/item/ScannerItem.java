package com.subnautica.item;

import com.subnautica.pda.Knowledge;
import com.subnautica.pda.ScanEntries;
import com.subnautica.pda.ScanEntry;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * The scanner: point it at something and the PDA writes down what it learns.
 *
 * <p>
 * It knows nothing about any particular block or creature. What is scannable comes from the
 * datapack registry of entries, so a server that adds a fish adds its databank page in the same
 * breath and this class never hears about it.
 *
 * <p>
 * Runs on the server only. The outcome is a message and a changed attachment, both of which the
 * server sends, so there is nothing for a client to guess at.
 */
public class ScannerItem extends PoweredItem
{
    /** Charge one scan costs, so a full scanner is good for twenty of them. */
    private static final int COST_PER_SCAN = 10;

    public ScannerItem(Properties properties, int capacity)
    {
        super(properties, capacity);
    }

    @Override
    public InteractionResult useOn(UseOnContext context)
    {
        Level level = context.getLevel();
        if (level.isClientSide() || !(context.getPlayer() instanceof ServerPlayer player))
        {
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return scan(player, context.getItemInHand(), ScanEntries.forBlock(level, level.getBlockState(context.getClickedPos())));
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity target, InteractionHand hand)
    {
        if (user.level().isClientSide() || !(user instanceof ServerPlayer player))
        {
            return InteractionResult.sidedSuccess(user.level().isClientSide());
        }
        return scan(player, stack, ScanEntries.forEntity(user.level(), target));
    }

    /**
     * One scan attempt, whatever was pointed at.
     *
     * <p>
     * Charge is only spent on a scan that found something and taught the player something. Paying
     * to be told "nothing here" would make the scanner feel broken, and paying again for an entry
     * already finished would punish a player for checking.
     */
    private InteractionResult scan(ServerPlayer player, ItemStack scanner, Optional<Holder.Reference<ScanEntry>> target)
    {
        if (target.isEmpty())
        {
            player.displayClientMessage(Component.translatable("item.subnautica.scanner.nothing"), true);
            return InteractionResult.CONSUME;
        }
        Holder.Reference<ScanEntry> entry = target.get();
        Component title = Component.translatable(titleKey(entry));

        if (Knowledge.knows(player, entry))
        {
            player.displayClientMessage(Component.translatable("item.subnautica.scanner.known", title), true);
            return InteractionResult.CONSUME;
        }
        if (charge(scanner) < COST_PER_SCAN)
        {
            player.displayClientMessage(Component.translatable("item.subnautica.scanner.flat"), true);
            return InteractionResult.CONSUME;
        }

        drain(scanner, COST_PER_SCAN);
        Knowledge.Outcome outcome = Knowledge.scan(player, entry);
        announce(player, title, outcome);
        player.level().playSound(null, player.blockPosition(), outcome.result() == Knowledge.Result.COMPLETED ? SoundEvents.PLAYER_LEVELUP : SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS,
            0.4F, outcome.result() == Knowledge.Result.COMPLETED ? 1.4F : 1.8F);
        return InteractionResult.SUCCESS;
    }

    /** Says where a fragment stands, so a player can tell progress from a dead end. */
    private static void announce(ServerPlayer player, Component title, Knowledge.Outcome outcome)
    {
        if (outcome.result() == Knowledge.Result.PROGRESSED)
        {
            player.displayClientMessage(Component.translatable("item.subnautica.scanner.progress", title, outcome.scans(), outcome.required()), true);
            return;
        }
        player.displayClientMessage(Component.translatable("item.subnautica.scanner.complete", title), true);
        outcome.unlocked().ifPresent(blueprint -> player
            .displayClientMessage(Component.translatable("item.subnautica.scanner.unlocked", Component.translatable("databank.subnautica.blueprint." + blueprint.getPath())), false));
    }

    /** Entry titles follow from the entry's id, which is why adding one needs no Java. */
    private static String titleKey(Holder.Reference<ScanEntry> entry)
    {
        return "databank." + entry.key().location().getNamespace() + "." + entry.key().location().getPath() + ".title";
    }
}
