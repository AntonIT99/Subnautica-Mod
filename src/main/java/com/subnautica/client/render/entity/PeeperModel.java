package com.subnautica.client.render.entity;

import com.subnautica.Subnautica;
import com.subnautica.entity.Peeper;

import net.minecraft.resources.ResourceLocation;

import software.bernie.geckolib.model.GeoModel;

/**
 * Picks the geometry, texture and animation by the peeper's variant, so three competing models can
 * swim in the same world at the same time and be judged against each other.
 *
 * <p>
 * Temporary by design: when one model wins, this collapses back to a defaulted model and the
 * losers' assets go with it.
 */
public class PeeperModel extends GeoModel<Peeper>
{
    @Override
    public ResourceLocation getModelResource(Peeper peeper)
    {
        return Subnautica.id("geo/entity/" + peeper.variant().asset() + ".geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(Peeper peeper)
    {
        return Subnautica.id("textures/entity/" + peeper.variant().asset() + ".png");
    }

    @Override
    public ResourceLocation getAnimationResource(Peeper peeper)
    {
        return Subnautica.id("animations/entity/" + peeper.variant().asset() + ".animation.json");
    }
}
