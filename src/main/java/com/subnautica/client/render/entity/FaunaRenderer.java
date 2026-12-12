package com.subnautica.client.render.entity;

import com.subnautica.entity.Fauna;

import net.minecraft.client.renderer.entity.EntityRendererProvider;

import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * One renderer for every species, because every species is drawn the same way: a GeckoLib model
 * whose files {@link FaunaModel} names.
 *
 * <p>
 * <b>No glowing layer, deliberately.</b> Several donors brought emissive maps and GeckoLib
 * 4.9.6's {@code AutoGlowingGeoLayer} is the obvious way to use them, but adding it renders every
 * creature's base texture pure black and leaves only the glow pixels. That was measured, not
 * guessed: with the layer a peeper is black on white concrete in Overworld noon while a vanilla
 * cod and an armour stand in the same frame are lit correctly; without it, all of them render in
 * colour. Not the textures, not the dimension, no shader pack loaded, and not the masks, which
 * are sparse where they should be. The emissive maps stay imported and unused.
 */
public class FaunaRenderer<T extends Fauna> extends GeoEntityRenderer<T>
{
    public FaunaRenderer(EntityRendererProvider.Context context)
    {
        super(context, new FaunaModel<>());
    }
}
