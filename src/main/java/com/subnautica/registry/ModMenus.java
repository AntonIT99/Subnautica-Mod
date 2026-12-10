package com.subnautica.registry;

import com.subnautica.Subnautica;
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

    private ModMenus()
    {}
}
