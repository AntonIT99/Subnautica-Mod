package com.subnautica.client.render.entity;

import com.subnautica.Subnautica;
import com.subnautica.entity.Peeper;

import net.minecraft.resources.ResourceLocation;

import software.bernie.geckolib.model.GeoModel;

/**
 * Picks the geometry, texture and animation by the peeper's variant, so every peeper the donors
 * hold can swim in the same world at once and be judged against the rest.
 *
 * <p>
 * Texture is asked for separately from geometry: nine of the thirteen variants are a donor's
 * texture worn by another donor's body, because they shipped no model of their own.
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
        return Subnautica.id("geo/entity/" + peeper.variant().model() + ".geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(Peeper peeper)
    {
        return Subnautica.id("textures/entity/" + peeper.variant().texture() + ".png");
    }

    @Override
    public ResourceLocation getAnimationResource(Peeper peeper)
    {
        return Subnautica.id("animations/entity/" + peeper.variant().model() + ".animation.json");
    }
}
