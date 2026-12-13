package com.subnautica.client.render.entity;

import net.minecraft.util.Mth;

import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

/**
 * Moves a creature the way the body that wore it on the 4546B map moved.
 *
 * <p>
 * That map has no animated models. Its creatures are items worn and held by invisible mobs - a
 * peeper is a skeleton's helmet, a reaper's head and body are a giant's two held items - and what
 * looks like motion is the wearer's own body: the head turning to where it looks, the arms
 * swinging. {@code scripts/cut-sprite-model.py} wraps each worn part in a bone named for the
 * slot it was worn in, and this turns that bone as vanilla turns the matching part of a humanoid.
 *
 * <p>
 * This is the GeckoLib half, for the peeper alone, whose picture was cut into bones of its own.
 * The pack's other creatures keep their item models and are posed on a real humanoid model by
 * {@link DressedRenderer}, hands included. The bone names are prefixed so that a donor model's own
 * {@code head} bone is never mistaken for a worn one: every other creature passes through here
 * untouched.
 */
final class HostRig
{
    /** The helmet slot's bone, as {@code cut-sprite-model.py} names it. */
    static final String HEAD = "host_head";

    private HostRig()
    {}

    /**
     * Turns the worn head as {@code HumanoidModel} turns a head: yaw by how far the head is turned
     * from the body, pitch by where it looks. A fish's look control points the head where it
     * swims, so the peeper leads its turns and noses up and down with its course.
     */
    static <T extends GeoAnimatable> void pose(GeoModel<T> model, AnimationState<T> state)
    {
        GeoBone head = model.getAnimationProcessor().getBone(HEAD);
        if (head == null)
        {
            return;
        }
        // Absent when a model is drawn other than as a living entity, such as in a screen.
        EntityModelData look = state.getData(DataTickets.ENTITY_MODEL_DATA);
        if (look == null)
        {
            return;
        }
        head.setRotX(look.headPitch() * Mth.DEG_TO_RAD);
        head.setRotY(look.netHeadYaw() * Mth.DEG_TO_RAD);
    }
}
