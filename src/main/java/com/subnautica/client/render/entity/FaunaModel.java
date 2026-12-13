package com.subnautica.client.render.entity;

import com.subnautica.Subnautica;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.FaunaVariant;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

/**
 * Picks the geometry, texture and animation for one creature.
 *
 * <p>
 * Where a species still has donors' versions competing, the individual's variant decides, so all
 * of them can swim in the same world at once and be judged against each other. Where it does not,
 * the files are named after the registry entry and a species needs no renderer of its own.
 *
 * <p>
 * Texture is asked for separately from geometry because a variant may be one donor's skin on the
 * same donor's other body - Below Zero's two peepers are one model - though never across donors.
 */
public class FaunaModel<T extends Fauna> extends GeoModel<T>
{
    private String assetName(T creature)
    {
        FaunaVariant variant = creature.variant();
        return variant != null ? variant.model() : BuiltInRegistries.ENTITY_TYPE.getKey(creature.getType()).getPath();
    }

    @Override
    public ResourceLocation getModelResource(T creature)
    {
        return Subnautica.id("geo/entity/" + assetName(creature) + ".geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(T creature)
    {
        FaunaVariant variant = creature.variant();
        String texture = variant != null ? variant.texture() : assetName(creature);
        return Subnautica.id("textures/entity/" + texture + ".png");
    }

    @Override
    public ResourceLocation getAnimationResource(T creature)
    {
        return Subnautica.id("animations/entity/" + assetName(creature) + ".animation.json");
    }

    /** After the keyframes, so a worn part turns with its wearer on top of its own swim. */
    @Override
    public void setCustomAnimations(T creature, long instanceId, AnimationState<T> state)
    {
        super.setCustomAnimations(creature, instanceId, state);
        HostRig.pose(this, state);
    }
}
