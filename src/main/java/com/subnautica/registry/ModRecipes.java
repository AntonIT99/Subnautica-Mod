package com.subnautica.registry;

import com.subnautica.Subnautica;
import com.subnautica.crafting.FabricatingRecipe;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.function.Supplier;

/** The fabricator's recipe type and the serializer that reads its data files. */
public final class ModRecipes
{
    public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Subnautica.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Subnautica.MOD_ID);

    /** One name for the type, its serializer and the id they share, so the three cannot drift. */
    private static final String FABRICATING_NAME = "fabricating";

    public static final Supplier<RecipeType<FabricatingRecipe>> FABRICATING = TYPES.register(FABRICATING_NAME, () -> RecipeType.simple(Subnautica.id(FABRICATING_NAME)));

    public static final Supplier<RecipeSerializer<FabricatingRecipe>> FABRICATING_SERIALIZER = SERIALIZERS.register(FABRICATING_NAME, FabricatingRecipe.Serializer::new);

    private ModRecipes()
    {}
}
