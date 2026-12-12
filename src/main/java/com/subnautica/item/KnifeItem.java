package com.subnautica.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A blade. The Survival Knife and the Thermoblade are one class, because the only difference
 * between them is how hot the edge is.
 *
 * <p>
 * It extends {@link SwordItem} rather than carrying its own attack modifiers so that everything
 * vanilla does for a sword keeps working - the sweep, the cooldown bar, the "cannot mine" rules,
 * the enchantments a server might allow. What a knife changes is the shape of the numbers: less
 * damage than a sword of the same tier and a much faster swing, which is what makes it the thing
 * you keep in hand while gathering rather than a weapon you draw.
 *
 * <p>
 * Neither tier wears out. Subnautica's knife does not, there is no anvil path to repair a titanium
 * blade here, and a tool that breaks forty blocks down with no way to mend it is a trap rather
 * than a cost.
 */
public class KnifeItem extends SwordItem
{
    private final boolean thermal;

    public KnifeItem(Tier tier, Properties properties, float damage, float speed, boolean thermal)
    {
        super(tier, properties.stacksTo(1).attributes(SwordItem.createAttributes(tier, damage, speed)));
        this.thermal = thermal;
    }

    /**
     * Whether the edge is hot enough to cook what it kills.
     *
     * <p>
     * Asked rather than compared against an item id, so a third blade needs no change in
     * {@link com.subnautica.equipment.ThermalCooking}, which is where the cooking happens.
     */
    public boolean isThermal()
    {
        return thermal;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
    {
        if (thermal)
        {
            tooltip.add(Component.translatable("item.subnautica.thermoblade.cooks").withStyle(ChatFormatting.GOLD));
        }
    }
}
