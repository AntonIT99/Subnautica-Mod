package com.subnautica.client.render.entity;

import com.subnautica.entity.Peeper;

import net.minecraft.client.renderer.entity.EntityRendererProvider;

import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * The peeper's own renderer, because it is the one creature with competing models.
 *
 * <p>
 * The glowing layer is here for the donor that brought an emissive map: {@code subnautica_flow}
 * ships one, and leaving it out would have compared its model without the lighting it was drawn
 * for. GeckoLib finds it by the {@code _glowmask} suffix and the variants without one simply do
 * not glow.
 */
public class PeeperRenderer extends GeoEntityRenderer<Peeper>
{
    public PeeperRenderer(EntityRendererProvider.Context context)
    {
        super(context, new PeeperModel());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
