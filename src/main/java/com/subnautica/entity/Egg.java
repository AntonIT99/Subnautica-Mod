package com.subnautica.entity;

/**
 * A spawn egg's two colours, which are one thing and are passed as one.
 *
 * <p>
 * Both are measured from the creature's own texture - the background from its mean colour and
 * the highlight from its brightest repeated one - so the eggs in a creative tab sort the way the
 * creatures themselves look. Kept together because two bare hex numbers side by side in an
 * argument list are the easiest thing in this project to transpose by accident.
 */
public record Egg(int background, int highlight)
{}
