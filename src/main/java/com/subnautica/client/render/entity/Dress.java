package com.subnautica.client.render.entity;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * How the 4546B map dressed one creature: which body wore it, and which model sat in which slot.
 *
 * <p>
 * Written by {@code scripts/import-donor-model.py} from the map's MythicMobs files, one file per
 * variant under {@code dress/}, named after the variant's model. A variant whose model has a
 * dress is drawn by {@link DressedRenderer} instead of GeckoLib.
 *
 * @param host
 *            the body the parts are worn on, whose pose moves them
 * @param length
 *            how long the drawn animal is made, in blocks
 * @param parts
 *            every model the body wears or holds
 */
record Dress(Host host, float length, List<Part> parts)
{
    /** The bodies the map disguised its creatures as. Only their poses matter; neither is drawn. */
    enum Host
    {
        /** Arms held out in front, swinging with an attack. */
        ZOMBIE,
        /** A plain humanoid: only its head turns for anything the map put on one. */
        SKELETON
    }

    /** Where a part is worn, as the map's {@code Equipment:} lines name the slots. */
    enum Slot
    {
        HEAD, MAINHAND, OFFHAND
    }

    /**
     * One worn or held model, and the twin drawn over it at full light, either of which may be
     * missing: a creature the pack made glow entirely has nothing to draw lit.
     */
    record Part(Slot slot, @Nullable ResourceLocation model, @Nullable ResourceLocation glow)
    {
        /** The model whose shape the part has, for measuring it. */
        @Nullable
        ResourceLocation shape()
        {
            return this.model != null ? this.model : this.glow;
        }
    }

    static Dress parse(JsonElement element)
    {
        JsonObject json = GsonHelper.convertToJsonObject(element, "dress");
        Host host = Host.valueOf(GsonHelper.getAsString(json, "host").toUpperCase(Locale.ROOT));
        float length = GsonHelper.getAsFloat(json, "length");
        List<Part> parts = new ArrayList<>();
        for (JsonElement entry : GsonHelper.getAsJsonArray(json, "parts"))
        {
            JsonObject part = GsonHelper.convertToJsonObject(entry, "part");
            Slot slot = Slot.valueOf(GsonHelper.getAsString(part, "slot").toUpperCase(Locale.ROOT));
            parts.add(new Part(slot, location(part, "model"), location(part, "glow")));
        }
        return new Dress(host, length, List.copyOf(parts));
    }

    @Nullable
    private static ResourceLocation location(JsonObject json, String key)
    {
        return json.has(key) ? ResourceLocation.parse(GsonHelper.getAsString(json, key)) : null;
    }
}
