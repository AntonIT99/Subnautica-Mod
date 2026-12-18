package com.subnautica.entity;

import java.util.List;

/**
 * The segments a donor draws behind a head, where it drew an animal in pieces rather than whole.
 *
 * <p>
 * Subnautica Ember builds its Reaper and its Ghost as a head entity with a row of segment entities
 * following it: one segment model, repeated, each a fixed distance behind the last and wearing a
 * skin chosen by its place in the row. This is that arrangement written down, in the donor's own
 * numbers brought to the scale the variant is drawn at, so that the renderer can lay the same
 * pieces out along one animal's body. Nothing is joined: the head stays a head and each segment a
 * segment, at the distances the donor set.
 *
 * @param model
 *            the segment's geometry, under {@code geo/entity}; its skins are this name with
 *            {@code _1}, {@code _2} and so on after it
 * @param spacing
 *            how far each segment sits behind the one before it, and the first behind the head, in
 *            blocks at the animal's ordinary size
 * @param headFront
 *            how far the head's model reaches ahead of its own origin, in the same blocks, so the
 *            head can be set with its nose at the front of the body
 * @param skins
 *            which skin each segment wears, from the one behind the head to the last; as many
 *            entries as there are segments
 */
public record Trail(String model, float spacing, float headFront, List<Integer> skins)
{
    /** How many segments follow the head. */
    public int segments()
    {
        return this.skins.size();
    }

    /** The texture a segment wears, under {@code textures/entity}. */
    public String skin(int segment)
    {
        return this.model + "_" + this.skins.get(segment);
    }

    /** How long the head and its segments reach from nose to the last segment's origin, in blocks. */
    public float reach()
    {
        return this.headFront + this.spacing * segments();
    }
}
