package com.subnautica.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.subnautica.Subnautica;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.FaunaVariant;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Draws a creature the way the 4546B map's client drew it: the pack's item models, worn and held
 * by a humanoid that is posed and never shown.
 *
 * <p>
 * Every step is vanilla's. The body is a zombie or skeleton {@link HumanoidModel}, posed by its own
 * {@code setupAnim} and, for a zombie, by {@link AnimationUtils#animateZombieArms}; a helmet goes
 * through {@link CustomHeadLayer#translateToHead}, a held part through the four lines of
 * {@code ItemInHandLayer}; and the model is drawn by the item renderer with its own display
 * transform. So the parts sit against each other exactly as on the map, and they move as the map's
 * did: a held part swings with the arm when the creature bites, a worn one turns with the head.
 *
 * <p>
 * Two things are ours. A worn part turns about its own middle rather than the neck, which sat a
 * block away from the drawn animal and swung it through an arc. And the whole creature is fitted
 * to its species' length and set on the middle of its hitbox, measured once from the models in
 * their resting pose, because the map sized its animals by hand for one disguise each and placed
 * them wherever that disguise left them.
 */
final class DressedRenderer
{
    /** Any item will do: the stack only has to be non-empty for the item renderer to draw. */
    private static final ItemStack CARRIER = new ItemStack(Items.STICK);
    private static final long QUAD_SEED = 42L;
    private static final int VERTEX_INTS = 8;
    private static final float MODEL_OFFSET_Y = -1.501F;

    private final HumanoidModel<LivingEntity> zombie;
    private final HumanoidModel<LivingEntity> skeleton;
    /** Measured once per dress; a dress that could not be measured is remembered as such, not retried every frame. */
    private final Map<Dress, Optional<Fit>> fits = new HashMap<>();

    DressedRenderer(EntityRendererProvider.Context context)
    {
        this.zombie = new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE));
        this.skeleton = new HumanoidModel<>(context.bakeLayer(ModelLayers.SKELETON));
    }

    void render(Fauna creature, Dress dress, float partialTick, PoseStack pose, MultiBufferSource buffers, int light)
    {
        HumanoidModel<LivingEntity> host = dress.host() == Dress.Host.ZOMBIE ? this.zombie : this.skeleton;
        Fit fit = this.fits.computeIfAbsent(dress, worn -> measure(worn, host, creature)).orElse(null);
        if (fit == null)
        {
            return;
        }

        float bodyYaw = Mth.rotLerp(partialTick, creature.yBodyRotO, creature.yBodyRot);
        float headYaw = Mth.wrapDegrees(Mth.rotLerp(partialTick, creature.yHeadRotO, creature.yHeadRot) - bodyYaw);
        Moment now = new Moment(creature.walkAnimation.position(partialTick), creature.walkAnimation.speed(partialTick), creature.tickCount + partialTick, headYaw,
            Mth.lerp(partialTick, creature.xRotO, creature.getXRot()), creature.getAttackAnim(partialTick));
        pose(host, dress, creature, now);
        // The head's turn is taken off the head and applied about each worn part's middle.
        float turnYaw = host.head.yRot;
        float turnPitch = host.head.xRot;
        host.head.yRot = 0.0F;
        host.head.xRot = 0.0F;

        FaunaVariant variant = creature.variant();
        float scale = fit.scale() * creature.size() * (variant != null ? variant.renderScale() : 1.0F);
        int overlay = LivingEntityRenderer.getOverlayCoords(creature, 0.0F);

        pose.pushPose();
        // Centred on the box, unless it is taller than the box: then stood on the box's floor, as a
        // fifteen-metre crabsquid on its four-block box would otherwise have its legs in the ground.
        pose.translate(0.0F, Math.max(creature.getBbHeight(), fit.height() * scale) / 2.0F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        pose.scale(scale, scale, scale);
        pose.translate(-fit.centre().x, -fit.centre().y, -fit.centre().z);
        toModelSpace(pose);
        List<Dress.Part> parts = dress.parts();
        for (int i = 0; i < parts.size(); i++)
        {
            Dress.Part part = parts.get(i);
            pose.pushPose();
            if (part.slot() == Dress.Slot.HEAD)
            {
                Vector3f middle = fit.middles().get(i);
                pose.translate(middle.x, middle.y, middle.z);
                pose.mulPose(new Quaternionf().rotationZYX(0.0F, turnYaw, turnPitch));
                pose.translate(-middle.x, -middle.y, -middle.z);
            }
            boolean left = place(pose, host, part.slot());
            ItemDisplayContext context = context(part.slot(), left);
            draw(part.model(), context, left, pose, buffers, light, overlay);
            draw(part.glow(), context, left, pose, buffers, LightTexture.FULL_BRIGHT, overlay);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void draw(@Nullable ResourceLocation id, ItemDisplayContext context, boolean left, PoseStack pose, MultiBufferSource buffers, int light, int overlay)
    {
        if (id != null)
        {
            Minecraft.getInstance().getItemRenderer().render(CARRIER, context, left, pose, buffers, light, overlay, model(id));
        }
    }

    private static BakedModel model(ResourceLocation id)
    {
        return Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(id));
    }

    /**
     * Poses the body as {@code LivingEntityRenderer} and the zombie's model would. Zombie arms
     * stay lowered: the map's disguises never raised them, and the parts were arranged against
     * that pose, so raising them would pull a stalker's held head off its worn body.
     */
    private static void pose(HumanoidModel<LivingEntity> host, Dress dress, Fauna creature, Moment moment)
    {
        host.attackTime = moment.attack();
        host.riding = false;
        host.young = false;
        host.setupAnim(creature, moment.limbSwing(), moment.limbSwingAmount(), moment.age(), moment.headYaw(), moment.headPitch());
        if (dress.host() == Dress.Host.ZOMBIE)
        {
            AnimationUtils.animateZombieArms(host.leftArm, host.rightArm, false, moment.attack(), moment.age());
        }
    }

    /** From the creature's frame to the humanoid model's, as {@code LivingEntityRenderer} does. */
    private static void toModelSpace(PoseStack pose)
    {
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, MODEL_OFFSET_Y, 0.0F);
    }

    /**
     * Moves to where a slot's item is drawn, as {@code CustomHeadLayer} and {@code ItemInHandLayer}
     * do. Answers whether it is the left hand, which mirrors the item's display transform.
     */
    private static boolean place(PoseStack pose, HumanoidModel<LivingEntity> host, Dress.Slot slot)
    {
        if (slot == Dress.Slot.HEAD)
        {
            host.head.translateAndRotate(pose);
            CustomHeadLayer.translateToHead(pose, false);
            return false;
        }
        HumanoidArm arm = slot == Dress.Slot.MAINHAND ? HumanoidArm.RIGHT : HumanoidArm.LEFT;
        host.translateToHand(arm, pose);
        pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        boolean left = arm == HumanoidArm.LEFT;
        pose.translate((left ? -1.0F : 1.0F) / 16.0F, 0.125F, -0.625F);
        return left;
    }

    private static ItemDisplayContext context(Dress.Slot slot, boolean left)
    {
        if (slot == Dress.Slot.HEAD)
        {
            return ItemDisplayContext.HEAD;
        }
        return left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
    }

    /**
     * Measures the dressed creature at rest: its extent in the creature's own frame, which gives
     * the scale and the centre, and each worn part's middle in the model's frame, which is where
     * that part turns.
     */
    private static Optional<Fit> measure(Dress dress, HumanoidModel<LivingEntity> host, Fauna creature)
    {
        pose(host, dress, creature, Moment.REST);
        PoseStack pose = new PoseStack();
        toModelSpace(pose);
        Matrix4f fromModel = new Matrix4f(pose.last().pose()).invert();
        Bounds all = new Bounds();
        List<Vector3f> middles = new ArrayList<>();
        for (Dress.Part part : dress.parts())
        {
            Bounds own = new Bounds();
            ResourceLocation shape = part.shape();
            if (shape != null)
            {
                pose.pushPose();
                boolean left = place(pose, host, part.slot());
                BakedModel model = model(shape);
                // What the item renderer does before it draws: the display transform, then the
                // model's 0-16 cube moved onto the origin.
                model.applyTransform(context(part.slot(), left), pose, left);
                pose.translate(-0.5F, -0.5F, -0.5F);
                own.addModel(model, pose.last().pose());
                pose.popPose();
            }
            all.add(own);
            middles.add(fromModel.transformPosition(own.middle()));
        }
        if (all.isEmpty())
        {
            Subnautica.LOGGER.error("Dress for {} draws nothing; its models did not load", creature.getType());
            return Optional.empty();
        }
        Vector3f size = all.size();
        float length = Math.max(size.x, size.z);
        float scale = dress.length() / length;
        Subnautica.LOGGER.info("Dressed {} on a {}: {} x {} x {} blocks as the map drew it, scaled {} to be {} long", creature.getType().getDescriptionId(), dress.host(), size.x, size.y, size.z,
            scale, dress.length());
        return Optional.of(new Fit(scale, all.middle(), size.y, List.copyOf(middles)));
    }

    /**
     * What poses the body at one instant, as {@code LivingEntityRenderer} hands it to a model.
     *
     * @param limbSwing
     *            how far the walk cycle has run
     * @param limbSwingAmount
     *            how hard it is swinging
     * @param age
     *            ticks lived, which drives the zombie's idle sway
     * @param headYaw
     *            how far the head is turned from the body, in degrees
     * @param headPitch
     *            where the head looks up or down, in degrees
     * @param attack
     *            how far through its bite it is, from 0 to 1
     */
    private record Moment(float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, float attack)
    {
        /** Standing still, looking ahead, not biting: the pose the models are measured in. */
        static final Moment REST = new Moment(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
    }

    /**
     * What a dress measured at rest.
     *
     * @param scale
     *            what makes it its species' length
     * @param centre
     *            the middle of everything drawn, in the creature's frame
     * @param height
     *            how tall everything drawn is, unscaled
     * @param middles
     *            each part's middle, in the humanoid model's frame
     */
    private record Fit(float scale, Vector3f centre, float height, List<Vector3f> middles)
    {}

    /** A box grown around transformed model vertices. */
    private static final class Bounds
    {
        private final Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
        private final Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);

        void addModel(BakedModel model, Matrix4f transform)
        {
            RandomSource random = RandomSource.create();
            List<Direction> sides = new ArrayList<>(List.of(Direction.values()));
            sides.add(null);
            for (Direction side : sides)
            {
                random.setSeed(QUAD_SEED);
                for (BakedQuad quad : model.getQuads(null, side, random))
                {
                    int[] vertices = quad.getVertices();
                    for (int at = 0; at + 2 < vertices.length; at += VERTEX_INTS)
                    {
                        Vector3f point = transform.transformPosition(Float.intBitsToFloat(vertices[at]), Float.intBitsToFloat(vertices[at + 1]), Float.intBitsToFloat(vertices[at + 2]),
                            new Vector3f());
                        this.min.min(point);
                        this.max.max(point);
                    }
                }
            }
        }

        void add(Bounds other)
        {
            if (!other.isEmpty())
            {
                this.min.min(other.min);
                this.max.max(other.max);
            }
        }

        boolean isEmpty()
        {
            return this.min.x > this.max.x;
        }

        Vector3f size()
        {
            return new Vector3f(this.max).sub(this.min);
        }

        Vector3f middle()
        {
            return isEmpty() ? new Vector3f() : new Vector3f(this.min).add(this.max).mul(0.5F);
        }
    }
}
