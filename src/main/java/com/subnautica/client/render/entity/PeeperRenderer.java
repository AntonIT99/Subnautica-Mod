package com.subnautica.client.render.entity;

import com.subnautica.entity.Peeper;

import net.minecraft.client.renderer.entity.EntityRendererProvider;

import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * The peeper's own renderer, because it is the one creature with competing models.
 *
 * <p>
 * <b>No glowing layer, deliberately.</b> Four of the thirteen donors brought an emissive map and
 * GeckoLib 4.9.6's {@code AutoGlowingGeoLayer} is the obvious way to use them, but adding it
 * renders every variant's base texture pure black and leaves only the glow pixels visible. That
 * was measured, not guessed: with the layer, a peeper is black on white concrete in Overworld
 * noon with a vanilla cod and an armour stand correctly lit in the same frame; without it, all
 * thirteen render in full colour in that same frame. It is not the textures, not the dimension,
 * not a shader pack - none was loaded - and not the masks, which are sparse where they should be,
 * between 1 % and 9 % opaque.
 *
 * <p>
 * So the four emissive maps are imported and unused for now. Thirteen models that can be seen beat
 * one donor's glowing eye, and the cause belongs in GeckoLib's court rather than in a workaround
 * written blind.
 */
public class PeeperRenderer extends GeoEntityRenderer<Peeper>
{
    public PeeperRenderer(EntityRendererProvider.Context context)
    {
        super(context, new PeeperModel());
    }
}
