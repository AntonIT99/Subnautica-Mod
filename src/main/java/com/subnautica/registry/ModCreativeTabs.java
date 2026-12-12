package com.subnautica.registry;

import com.subnautica.Subnautica;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;

/** Creative tabs. Content is grouped by game of origin once there is more than one tab. */
public final class ModCreativeTabs
{
    public static final DeferredRegister<CreativeModeTab> REGISTER = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Subnautica.MOD_ID);

    /**
     * The tab exists before its contents do, so P3 only has to add items to
     * {@link ModItems}. Its icon is a vanilla item on purpose: a registered placeholder item
     * would have to be removed again, which is the mistake P0 cleaned up.
     */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = REGISTER.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.subnautica.main"))
        .icon(() -> Items.HEART_OF_THE_SEA.getDefaultInstance()).displayItems((parameters, output) -> ModItems.REGISTER.getEntries().forEach(item -> output.accept(item.get()))).build());

    public static void addSpawnEggs(BuildCreativeModeTabContentsEvent event)
    {
        if (event.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS))
        {
            ModItems.REGISTER.getEntries().stream().map(DeferredHolder::get).filter(SpawnEggItem.class::isInstance).forEach(event::accept);
        }
    }

    private ModCreativeTabs()
    {}
}
