package com.subnautica.registry;

import com.subnautica.Subnautica;
import com.subnautica.menu.DiveGearMenu;
import com.subnautica.menu.FabricatorMenu;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;

import java.util.function.Supplier;

/** Menus. Each one is a screen the server can open on a client and keep in step with. */
public final class ModMenus
{
    public static final DeferredRegister<MenuType<?>> REGISTER = DeferredRegister.create(Registries.MENU, Subnautica.MOD_ID);

    public static final Supplier<MenuType<FabricatorMenu>> FABRICATOR = REGISTER.register("fabricator",
        () -> IMenuTypeExtension.create((containerId, inventory, data) -> new FabricatorMenu(containerId, inventory)));

    /**
     * The dive gear screen. It has no extra data to send on opening: whose gear it is follows
     * from who asked, and the slots themselves come down the ordinary container sync.
     */
    public static final Supplier<MenuType<DiveGearMenu>> DIVE_GEAR = REGISTER.register("dive_gear",
        () -> IMenuTypeExtension.create((containerId, inventory, data) -> new DiveGearMenu(containerId, inventory)));

    private ModMenus()
    {}
}
