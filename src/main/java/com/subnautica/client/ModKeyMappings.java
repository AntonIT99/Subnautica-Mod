package com.subnautica.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.KeyMapping;

/**
 * Key bindings. Client-only, and bound to keys vanilla leaves free so that a fresh install does
 * not start with a conflict the player has to go and resolve.
 */
public final class ModKeyMappings
{
    private static final String CATEGORY = "key.categories.subnautica";

    /** P for PDA. Unbound in vanilla, and next to nothing destructive. */
    public static final KeyMapping DATABANK = new KeyMapping("key.subnautica.databank", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_P, CATEGORY);

    /**
     * G for gear. Unbound in vanilla, next to the movement keys, and far from anything that drops
     * or throws what the player is holding.
     */
    public static final KeyMapping DIVE_GEAR = new KeyMapping("key.subnautica.dive_gear", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);

    private ModKeyMappings()
    {}
}
