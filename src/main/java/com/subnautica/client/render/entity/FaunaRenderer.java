package com.subnautica.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.subnautica.entity.Burrower;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.FaunaVariant;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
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
    /** How much of a buried creature's height goes under the seabed. */
    private static final float BURIED_DEPTH = 0.8F;

    private final DressedRenderer dressed;

    public FaunaRenderer(EntityRendererProvider.Context context)
    {
        super(context, new FaunaModel<>());
        this.dressed = new DressedRenderer(context);
    }

    /**
     * Hands a variant the 4546B map dressed to {@link DressedRenderer}, which draws the pack's item
     * models on a humanoid's pose; everything else is GeckoLib's.
     */
    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight)
    {
        FaunaVariant variant = entity.variant();
        Dress dress = variant != null ? DressBook.forModel(variant.model()) : null;
        if (dress == null)
        {
            // A variant declared in code whose files were never imported has no model to bake.
            // GeckoLib throws on that, every frame, so it is left undrawn instead.
            if (!GeckoLibCache.getBakedModels().containsKey(getGeoModel().getModelResource(entity)))
            {
                return;
            }
            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
            return;
        }
        this.dressed.render(entity, dress, partialTick, poseStack, bufferSource, packedLight);
        if (shouldShowName(entity))
        {
            renderNameTag(entity, entity.getDisplayName(), poseStack, bufferSource, packedLight, partialTick);
        }
    }

    /**
     * Applies the variant's own scale.
     *
     * <p>
     * Done here rather than through {@code withScale}, which belongs to the renderer and so would
     * be one number for every creature it draws. This renderer draws them all, and each donor's
     * model has its own size.
     */
    @Override
    public void scaleModelForRender(float widthScale, float heightScale, PoseStack poseStack, T animatable, BakedGeoModel model, boolean isReRender, float partialTick, int packedLight,
        int packedOverlay)
    {
        FaunaVariant variant = animatable.variant();
        // The variant says how big the species is drawn; the individual says how big it grew.
        float scale = (variant != null ? variant.renderScale() : 1.0F) * animatable.size();
        float lift = variant != null ? variant.renderOffsetY() * animatable.size() : 0.0F;
        if (lift != 0.0F)
        {
            // Before the scale, so the figure means blocks in the world rather than model units -
            // blocks at the variant's ordinary size, so a larger individual is lifted further, as
            // the feet the lift brings to the floor are further below its origin.
            poseStack.translate(0.0F, lift, 0.0F);
        }
        // A burrower in the seabed is drawn sunk into it rather than hidden outright: a little of
        // the back stays proud of the sand, which is the only warning the ambush gives and the
        // only thing telling a hidden shark from an empty floor.
        if (animatable instanceof Burrower burrower && burrower.isBuried())
        {
            poseStack.translate(0.0F, -animatable.getBbHeight() * BURIED_DEPTH, 0.0F);
        }
        super.scaleModelForRender(widthScale * scale, heightScale * scale, poseStack, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
    }
}
