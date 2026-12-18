package com.subnautica.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.subnautica.Subnautica;
import com.subnautica.entity.Burrower;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.FaunaVariant;
import com.subnautica.entity.Leviathan;
import com.subnautica.entity.Segmented;
import com.subnautica.entity.Trail;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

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
            Trail trail = variant instanceof Segmented segmented ? segmented.trail() : null;
            if (trail == null)
            {
                super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
            }
            else
            {
                renderTrailed(entity, trail, entityYaw, partialTick, poseStack, bufferSource, packedLight);
            }
            return;
        }
        this.dressed.render(entity, dress, partialTick, poseStack, bufferSource, packedLight);
        if (shouldShowName(entity))
        {
            renderNameTag(entity, entity.getDisplayName(), poseStack, bufferSource, packedLight, partialTick);
        }
    }

    /**
     * Draws an animal its donor built in pieces: the head, then its segments behind it.
     *
     * <p>
     * The body is centred on the entity, so the head is moved forward until its nose is at the
     * front of the body, and each segment is drawn one link further back along the heading. A
     * segment is the same pass GeckoLib makes for a layer, a second model through this renderer:
     * it gets the variant's scale and the animal's turn like the head, and it is not animated,
     * because the donor's segments are not. The row is straight. Ember's bends as the animal
     * turns, each segment following the one before; that would be a body simulated on the
     * server, and this is only its drawing.
     *
     * <p>
     * A segment whose model was never imported is left out, as a whole animal's would be.
     */
    private void renderTrailed(T entity, Trail trail, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight)
    {
        float size = entity.size();
        Vec3 heading = Vec3.directionFromRotation(0.0F, Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot));
        double bodyLength = entity instanceof Leviathan leviathan ? leviathan.length() : trail.reach() * size;
        double head = bodyLength / 2.0D - trail.headFront() * size;

        poseStack.pushPose();
        poseStack.translate(heading.x * head, 0.0D, heading.z * head);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        poseStack.popPose();

        BakedGeoModel segment = GeckoLibCache.getBakedModels().get(Subnautica.id("geo/entity/" + trail.model() + ".geo.json"));
        if (segment == null)
        {
            return;
        }
        for (int index = 0; index < trail.segments(); index++)
        {
            double behind = head - (index + 1) * trail.spacing() * size;
            RenderType skin = RenderType.entityCutoutNoCull(Subnautica.id("textures/entity/" + trail.skin(index) + ".png"));
            poseStack.pushPose();
            poseStack.translate(heading.x * behind, 0.0D, heading.z * behind);
            reRender(segment, poseStack, bufferSource, entity, skin, bufferSource.getBuffer(skin), partialTick, packedLight, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
            poseStack.popPose();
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
