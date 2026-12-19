package com.subnautica.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.subnautica.Subnautica;
import com.subnautica.entity.Burrower;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.FaunaVariant;
import com.subnautica.entity.Leviathan;
import com.subnautica.entity.Segmented;
import com.subnautica.entity.Trail;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * One renderer for every species, because every species is drawn the same way: a GeckoLib model
 * whose files {@link FaunaModel} names.
 *
 * <p>
 * <b>Glow is drawn by a layer of our own.</b> GeckoLib 4.9.6's {@code AutoGlowingGeoLayer} is the
 * obvious way to use the donors' glow maps, but adding it renders every creature's base texture
 * pure black and leaves only the glow pixels. That was measured, not guessed: with the layer a
 * peeper is black on white concrete in Overworld noon while a vanilla cod and an armour stand in
 * the same frame are lit correctly; without it, all of them render in colour. {@link Glow} draws
 * the model a second time over the first instead, which leaves the skin alone.
 */
public class FaunaRenderer<T extends Fauna> extends GeoEntityRenderer<T>
{
    /** How much of a buried creature's height goes under the seabed. */
    private static final float BURIED_DEPTH = 0.8F;

    /** Every channel full: a pass drawn in its skin's own colours. */
    private static final int WHITE = 0xFFFFFFFF;

    private final DressedRenderer dressed;

    public FaunaRenderer(EntityRendererProvider.Context context)
    {
        super(context, new FaunaModel<>());
        this.dressed = new DressedRenderer(context);
        addRenderLayer(new Glow());
    }

    /**
     * Hands a variant the 4546B map dressed to {@link DressedRenderer}, which draws the pack's item
     * models on a humanoid's pose; everything else is GeckoLib's.
     */
    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight)
    {
        FaunaVariant variant = entity.variant();
        float forward = variant != null ? variant.renderOffsetForward() * entity.size() : 0.0F;
        poseStack.pushPose();
        if (forward != 0.0F)
        {
            // Set forward along the heading, so the model lies on the body the animal has.
            Vec3 heading = Vec3.directionFromRotation(0.0F, Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot));
            poseStack.translate(heading.x * forward, 0.0D, heading.z * forward);
        }
        draw(entity, variant, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }

    private void draw(T entity, FaunaVariant variant, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight)
    {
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
     * front of the body. Each segment is then set down one link further back along the body as
     * {@link Leviathan} has laid it out, which bends where the animal has turned or dived, and
     * turned to point the way the body runs there. A segment is the same pass GeckoLib makes for a layer, a
     * second model through this renderer: it gets the variant's scale like the head, and it is not
     * animated, because the donor's segments are not.
     *
     * <p>
     * A segment whose model was never imported is left out, as a whole animal's would be.
     */
    private void renderTrailed(T entity, Trail trail, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight)
    {
        float size = entity.size();
        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        Vec3 heading = Vec3.directionFromRotation(0.0F, bodyYaw);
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
        boolean ghostly = entity.variant().finish() == FaunaVariant.Finish.GHOSTLY;
        float scale = entity.variant().renderScale() * size;
        Vec3 origin = entity.getPosition(partialTick);
        for (int index = 0; index < trail.segments(); index++)
        {
            double behindNose = (trail.headFront() + (index + 1) * trail.spacing()) * size;
            Vec3 at = heading.scale(bodyLength / 2.0D - behindNose);
            Vec3 pointing = heading;
            if (entity instanceof Leviathan leviathan)
            {
                at = leviathan.bodyPoint(behindNose, partialTick).subtract(origin);
                pointing = leviathan.bodyDirection(behindNose, partialTick);
            }
            ResourceLocation skin = Subnautica.id("textures/entity/" + trail.skin(index) + ".png");
            poseStack.pushPose();
            poseStack.translate(at.x, at.y, at.z);
            // A second pass through GeckoLib is turned to the animal's own heading, like the first,
            // but not scaled: a segment drawn here came out a quarter of the head's size. So the
            // heading's turn is taken off again, innermost, and the segment is turned as a living
            // thing is turned to its yaw, but to the yaw the body has at this point, and tipped to
            // the body's climb there about its own side-to-side axis, nose up for a climb. Turning
            // it to its yaw outright, on top of GeckoLib's, set every segment of an animal facing
            // west a quarter turn out, and looked right only on one facing north.
            float yaw = (float) (Mth.atan2(-pointing.x, pointing.z) * Mth.RAD_TO_DEG);
            float climb = (float) (Math.asin(Mth.clamp(pointing.y, -1.0D, 1.0D)) * Mth.RAD_TO_DEG);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(climb));
            poseStack.mulPose(Axis.YP.rotationDegrees(bodyYaw - 180.0F));
            poseStack.scale(scale, scale, scale);
            RenderType body = ghostly ? RenderType.entityTranslucent(skin) : RenderType.entityCutoutNoCull(skin);
            reRender(segment, poseStack, bufferSource, entity, body, bufferSource.getBuffer(body), partialTick, packedLight, OverlayTexture.NO_OVERLAY, WHITE);
            if (ghostly)
            {
                RenderType glow = RenderType.eyes(skin);
                reRender(segment, poseStack, bufferSource, entity, glow, bufferSource.getBuffer(glow), partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, WHITE);
            }
            poseStack.popPose();
        }
    }

    /** A variant finished as a ghost is drawn translucent; everything else as GeckoLib draws it. */
    @Override
    public RenderType getRenderType(T animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick)
    {
        FaunaVariant variant = animatable.variant();
        return variant != null && variant.finish() == FaunaVariant.Finish.GHOSTLY ? RenderType.entityTranslucent(texture) : super.getRenderType(animatable, texture, bufferSource, partialTick);
    }

    /**
     * What lights itself: the model once more at full brightness, wearing only what glows. It is the
     * pass every donor's renderer makes, and it touches neither the skin nor the first pass.
     */
    private final class Glow extends GeoRenderLayer<T>
    {
        /**
         * Whether each glow map asked for exists. Most skins have none, and asking the resource
         * manager for every creature every frame is a search through every pack. Renderers are
         * built anew when resources reload, so this never outlives the packs it was read from.
         */
        private final Map<ResourceLocation, Boolean> shipped = new HashMap<>();

        private Glow()
        {
            super(FaunaRenderer.this);
        }

        @Override
        public void render(PoseStack poseStack, T animatable, BakedGeoModel bakedModel, RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick,
            int packedLight, int packedOverlay)
        {
            FaunaVariant variant = animatable.variant();
            if (variant == null || animatable.isInvisible())
            {
                return;
            }
            if (variant.finish() == FaunaVariant.Finish.GHOSTLY)
            {
                // Its own skin is its glow, head and segments alike; see renderTrailed.
                glow(RenderType.eyes(getTextureResource(animatable)), poseStack, animatable, bakedModel, bufferSource, partialTick);
                return;
            }
            for (String name : variant.glow(animatable.tickCount))
            {
                ResourceLocation mask = Subnautica.id("textures/entity/" + name + ".png");
                if (this.shipped.computeIfAbsent(mask, Glow::exists))
                {
                    RenderType light = RenderType.EYES.apply(mask, variant.glowAdds() ? RenderStateShard.ADDITIVE_TRANSPARENCY : RenderStateShard.TRANSLUCENT_TRANSPARENCY);
                    glow(light, poseStack, animatable, bakedModel, bufferSource, partialTick);
                }
            }
        }

        private void glow(RenderType light, PoseStack poseStack, T animatable, BakedGeoModel bakedModel, MultiBufferSource bufferSource, float partialTick)
        {
            getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, light, bufferSource.getBuffer(light), partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, WHITE);
        }

        private static boolean exists(ResourceLocation texture)
        {
            return Minecraft.getInstance().getResourceManager().getResource(texture).isPresent();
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
        // A second pass over a model already set down is not lifted again.
        float lift = variant != null && !isReRender ? variant.renderOffsetY() * animatable.size() : 0.0F;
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
