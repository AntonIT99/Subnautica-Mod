package com.subnautica.survival;

import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.item.OxygenTankItem;
import com.subnautica.registry.ModDataComponents;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.OptionalInt;

/**
 * Swapping a spent tank for a charged one without the diver having to open their inventory
 * forty blocks down.
 *
 * <p>
 * Deliberately not written against a player. It takes the worn slot from a {@link LivingEntity}
 * and the candidates from a {@link Container}, which is all the rule needs and what makes it
 * testable: a player cannot be created in a game test without joining one, and joining runs the
 * attachment sync, which has nothing to do with tanks.
 *
 * <p>
 * Nothing here merges charges. A tank is a single item carrying its own number, so a handoff moves
 * two stacks past each other and both keep what they had — the half-empty one is still half full
 * when it comes round again.
 */
public final class TankHandoff
{
    private TankHandoff()
    {}

    /**
     * The gated entry point the survival loop calls, once per tick, before it decides which air
     * system is in force. One call site for both systems, because a diver whose tank runs dry
     * wants the spare whether this world drowns them our way or Minecraft's.
     *
     * <p>
     * An automatic swap is a rule that acts without being asked, so it sits behind a feature
     * switch like every other one. With the switch off a player still changes tanks by hand, since
     * equipping an item is never gated.
     */
    public static void consider(ServerPlayer player)
    {
        if (shouldHandOff(player.getItemBySlot(EquipmentSlot.CHEST), player.level()))
        {
            handOff(player, player.getInventory());
        }
    }

    /**
     * Whether an automatic swap is allowed here and called for now.
     *
     * <p>
     * Its own method so the switch can be tested without a player: a game test cannot create one
     * without joining it, and joining runs the attachment sync.
     *
     * <p>
     * Only a tank that has run out gets replaced. An empty chest slot is left alone — a diver
     * wearing no tank has not asked for one, and being dressed by the game is worse than being out
     * of air.
     */
    public static boolean shouldHandOff(ItemStack worn, Level level)
    {
        return FeatureSettings.isEnabled(Feature.AUTOMATIC_TANK_HANDOFF, level) && worn.getItem() instanceof OxygenTankItem && OxygenTankItem.charge(worn) <= 0;
    }

    /**
     * Moves the best charged spare into the worn slot and the spent tank into its place.
     *
     * @return whether a swap happened
     */
    public static boolean handOff(LivingEntity diver, Container candidates)
    {
        ItemStack worn = diver.getItemBySlot(EquipmentSlot.CHEST);
        OptionalInt choice = chooseSpare(candidates, worn);
        if (choice.isEmpty())
        {
            return false;
        }
        ItemStack spare = candidates.getItem(choice.getAsInt());
        candidates.setItem(choice.getAsInt(), worn);
        diver.setItemSlot(EquipmentSlot.CHEST, spare);
        return true;
    }

    /**
     * Which spare to reach for: the one the player marked, or else the fullest.
     *
     * <p>
     * A marked tank wins even when another holds more air, because the mark is an instruction and
     * guessing better than the player is not this code's job. Among unmarked tanks the fullest wins,
     * which keeps a diver from cycling through four nearly empty tanks one swap at a time.
     *
     * @param worn
     *            the stack already in the slot, skipped by identity so a container that includes
     *            the worn slot cannot offer it back
     */
    public static OptionalInt chooseSpare(Container candidates, ItemStack worn)
    {
        int best = -1;
        int bestCharge = 0;
        boolean bestIsMarked = false;
        for (int slot = 0; slot < candidates.getContainerSize(); slot++)
        {
            ItemStack stack = candidates.getItem(slot);
            if (stack == worn || !(stack.getItem() instanceof OxygenTankItem))
            {
                continue;
            }
            int charge = OxygenTankItem.charge(stack);
            if (charge <= 0)
            {
                continue;
            }
            boolean marked = isMarkedAsSpare(stack);
            if (marked && !bestIsMarked || marked == bestIsMarked && charge > bestCharge)
            {
                best = slot;
                bestCharge = charge;
                bestIsMarked = marked;
            }
        }
        return best < 0 ? OptionalInt.empty() : OptionalInt.of(best);
    }

    /** Whether the player has marked this tank as the one to reach for next. */
    public static boolean isMarkedAsSpare(ItemStack stack)
    {
        return stack.getOrDefault(ModDataComponents.PREFERRED_SPARE.get(), false);
    }

    /** Marks or unmarks a tank, and returns what it now is. */
    public static boolean toggleMark(ItemStack stack)
    {
        boolean marked = !isMarkedAsSpare(stack);
        stack.set(ModDataComponents.PREFERRED_SPARE.get(), marked);
        return marked;
    }
}
