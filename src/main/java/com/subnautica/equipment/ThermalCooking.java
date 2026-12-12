package com.subnautica.equipment;

import com.subnautica.item.KnifeItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * The Thermoblade cooks what it kills.
 *
 * <p>
 * Subnautica's heat blade is the quality-of-life upgrade over the survival knife: the same cut,
 * and the fish comes up cooked. Here that is the same promise kept with Minecraft's own smelting
 * recipes - whatever a furnace would make of the drop is what the blade makes of it - so a mod or
 * a datapack that adds a fish gets the behaviour without this class hearing about it.
 *
 * <p>
 * It runs on the drops rather than on the kill so it catches every drop a creature makes,
 * including loot tables we have not written yet, and so that a drop with no smelting recipe simply
 * passes through.
 */
public final class ThermalCooking
{
    private ThermalCooking()
    {}

    public static void register(IEventBus gameEventBus)
    {
        gameEventBus.addListener(LivingDropsEvent.class, ThermalCooking::onDrops);
    }

    private static void onDrops(final LivingDropsEvent event)
    {
        if (!(event.getSource().getEntity() instanceof LivingEntity killer) || !(killer.getMainHandItem().getItem() instanceof KnifeItem knife) || !knife.isThermal())
        {
            return;
        }
        Level level = event.getEntity().level();
        if (!(level instanceof ServerLevel server))
        {
            return;
        }
        for (ItemEntity drop : event.getDrops())
        {
            cook(server, drop);
        }
    }

    /**
     * Replaces a drop with what a furnace would make of it, keeping the count.
     *
     * <p>
     * The count is carried over rather than taken from the recipe because a smelting recipe
     * describes one item going in, and three raw fish should come out as three cooked ones rather
     * than one.
     */
    private static void cook(ServerLevel level, ItemEntity drop)
    {
        ItemStack raw = drop.getItem();
        level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(raw), level).map(recipe -> recipe.value().getResultItem(level.registryAccess()))
            .filter(result -> !result.isEmpty()).ifPresent(result ->
            {
                ItemStack cooked = result.copy();
                cooked.setCount(result.getCount() * raw.getCount());
                drop.setItem(cooked);
            });
    }
}
