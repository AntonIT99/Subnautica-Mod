package com.subnautica.crafting;

import com.mojang.serialization.Codec;
import com.subnautica.registry.ModItems;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * The fabricator's top-level tabs, as the game files its blueprints.
 *
 * <p>
 * Subnautica's fabricator opens on four: Resources (basic and advanced materials, electronics),
 * Sustenance (food and water), Personal (equipment and tools) and Deployables. A recipe names its
 * tab in its own data, so a datapack that adds one decides where it is found. Sustenance has no
 * recipes until food exists, and the screen hides a tab that has none.
 */
public enum FabricatorTab implements StringRepresentable
{
    RESOURCES(ModItems.TITANIUM_INGOT::get), SUSTENANCE(ModItems.FIRST_AID_KIT::get), PERSONAL(ModItems.OXYGEN_TANK::get), DEPLOYABLES(ModItems.SEAGLIDE::get);

    public static final Codec<FabricatorTab> CODEC = StringRepresentable.fromEnum(FabricatorTab::values);

    private final Supplier<? extends ItemLike> icon;

    FabricatorTab(Supplier<? extends ItemLike> icon)
    {
        this.icon = icon;
    }

    /** A stack to draw on the tab: an item from it, since the game's own tab icons are art we lack. */
    public ItemStack icon()
    {
        return new ItemStack(icon.get());
    }

    public Component title()
    {
        return Component.translatable("container.subnautica.fabricator.tab." + getSerializedName());
    }

    @Override
    public String getSerializedName()
    {
        return name().toLowerCase(Locale.ROOT);
    }
}
