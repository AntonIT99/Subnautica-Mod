package com.subnautica.client.render.entity;

import com.subnautica.entity.Fauna;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * One renderer for every species. GeckoLib's defaulted model derives the geometry, texture and
 * animation paths from the entity's registry name, so a new creature needs assets under the usual
 * three folders and no renderer of its own.
 *
 * <p>
 * The model is built without head tracking: these are fish whose heads are part of the body, and
 * asking GeckoLib to turn a bone that does not exist buys nothing.
 */
public class FaunaRenderer<T extends Fauna> extends GeoEntityRenderer<T>
{
    public FaunaRenderer(EntityRendererProvider.Context context, ResourceLocation asset)
    {
        super(context, new DefaultedEntityGeoModel<>(asset));
    }
}
