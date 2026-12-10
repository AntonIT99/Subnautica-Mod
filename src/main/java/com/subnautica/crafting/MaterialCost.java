package com.subnautica.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * One line of a fabricator recipe: what material, and how much of it.
 *
 * <p>
 * Minecraft's own {@link Ingredient} carries no count, because a crafting grid expresses amount
 * by filling more cells. A fabricator has no grid — it reads "ten titanium" off a list — so the
 * count has to live somewhere, and this is it.
 *
 * @param ingredient
 *            what satisfies this line; a tag works as well as an item
 * @param count
 *            how many, defaulting to one so simple recipes stay short to write
 */
public record MaterialCost(Ingredient ingredient, int count)
{
    public static final Codec<MaterialCost> CODEC = RecordCodecBuilder.create(instance -> instance
        .group(Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(MaterialCost::ingredient), ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(MaterialCost::count))
        .apply(instance, MaterialCost::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MaterialCost> STREAM_CODEC = StreamCodec.composite(Ingredient.CONTENTS_STREAM_CODEC, MaterialCost::ingredient, ByteBufCodecs.VAR_INT,
        MaterialCost::count, MaterialCost::new);
}
