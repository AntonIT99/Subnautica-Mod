package com.subnautica.client.render;

import com.subnautica.item.WornGearItem;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

/**
 * The client half of {@link WornGearItem}: one GeckoLib armour renderer per piece, found by the
 * piece's own {@link WornGearItem#wornModel() model name}, so a new piece needs its model files
 * and nothing here.
 */
public final class WornGearRendering
{
    private WornGearRendering()
    {}

    public static void register()
    {
        WornGearItem.drawWith(gear -> new Worn(gear.wornModel()));
    }

    private static final class Worn implements GeoRenderProvider
    {
        private final ResourceLocation model;
        private GeoArmorRenderer<WornGearItem> renderer;

        Worn(ResourceLocation model)
        {
            this.model = model;
        }

        @Override
        public <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(T wearer, ItemStack stack, EquipmentSlot slot, HumanoidModel<T> original)
        {
            // Built on first draw rather than with the provider: the renderer bakes vanilla's
            // armour model layer in its constructor, and GeckoLib does not promise to ask for the
            // provider only after those layers exist.
            if (renderer == null)
            {
                renderer = new GeoArmorRenderer<>(new DefaultedItemGeoModel<>(model));
            }
            return renderer;
        }
    }
}
