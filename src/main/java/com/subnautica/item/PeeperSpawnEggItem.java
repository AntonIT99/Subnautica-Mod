package com.subnautica.item;

import com.subnautica.Subnautica;
import com.subnautica.entity.PeeperVariant;
import com.subnautica.registry.ModEntities;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/**
 * One spawn egg per competing peeper model, so the choice between them can be made in the water
 * with all three to hand rather than from a table of bone counts.
 *
 * <p>
 * The variant travels in the stack's {@code entity_data} component, which vanilla applies to
 * whatever the egg spawns; no spawning code is overridden here. The tooltip names the mod the
 * model came out of, because an unattributed comparison cannot be acted on afterwards — the
 * licence of the winner has to be findable without re-deriving which donor it was.
 */
public class PeeperSpawnEggItem extends DeferredSpawnEggItem
{
    private final PeeperVariant variant;

    public PeeperSpawnEggItem(PeeperVariant variant)
    {
        super(ModEntities.PEEPER, variant.eggBackground(), variant.eggHighlight(), properties(variant));
        this.variant = variant;
    }

    private static Item.Properties properties(PeeperVariant variant)
    {
        CompoundTag tag = new CompoundTag();
        // Vanilla ignores entity data whose id does not match what the egg spawns, so it is named.
        tag.putString("id", Subnautica.id("peeper").toString());
        tag.putInt("Variant", variant.ordinal());
        return new Item.Properties().component(DataComponents.ENTITY_DATA, CustomData.of(tag));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
    {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.subnautica.model_from", this.variant.donor()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.subnautica.model_licence", this.variant.licence()).withStyle(ChatFormatting.DARK_GRAY));
    }
}
