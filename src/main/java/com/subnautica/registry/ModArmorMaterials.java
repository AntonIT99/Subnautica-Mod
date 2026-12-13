package com.subnautica.registry;

import com.subnautica.Subnautica;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;
import java.util.Map;

/**
 * The materials worn gear is made of.
 *
 * <p>
 * A material is what decides the armour points, the toughness, the sound of putting it on and the
 * texture drawn on the player; an {@link ArmorItem} is only a material plus a slot. Keeping them
 * here rather than in {@link ModItems} means the suit line's numbers sit together, where a second
 * tier can be compared against the first instead of hunted for.
 *
 * <p>
 * No repair ingredient: nothing in the mod wears out yet, and an anvil recipe for a suit that
 * never takes damage would be a promise we have not kept. Add one when the suit can break.
 */
public final class ModArmorMaterials
{
    public static final DeferredRegister<ArmorMaterial> REGISTER = DeferredRegister.create(Registries.ARMOR_MATERIAL, Subnautica.MOD_ID);

    /**
     * The Reinforced Dive Suit: in Subnautica the thing you put on before the creatures stop being
     * scenery. Three points on the legs with a point of toughness is deliberately modest - a diver
     * in a suit should last a second bite, not ignore the first.
     *
     * <p>
     * The layer name is the texture's: vanilla resolves it to
     * {@code textures/models/armor/reinforced_dive_suit_layer_2.png}, and leggings draw the inner
     * layer, which is the one mcnautica ships.
     */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> REINFORCED_DIVE_SUIT = REGISTER.register("reinforced_dive_suit", () -> new ArmorMaterial(Map.of(ArmorItem.Type.LEGGINGS, 3), 9,
        ModSounds.GEAR_EQUIP, () -> Ingredient.EMPTY, List.of(new ArmorMaterial.Layer(Subnautica.id("reinforced_dive_suit"))), 1.0F, 0.0F));

    /**
     * What a rebreather and a pair of fins are made of: nothing that stops a bite. They are armour
     * to Minecraft only because vanilla's armour layer is the one place a worn model is drawn - see
     * {@link com.subnautica.item.WornGearItem}.
     *
     * <p>
     * No texture layers: GeckoLib draws these pieces in place of vanilla's armour, so a layer would
     * name a texture nothing reads. If GeckoLib's hook ever stopped applying, no layers means
     * vanilla draws nothing rather than a missing-texture checkerboard.
     */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> DIVING_GEAR = REGISTER.register("diving_gear",
        () -> new ArmorMaterial(Map.of(), 0, ModSounds.GEAR_EQUIP, () -> Ingredient.EMPTY, List.of(), 0.0F, 0.0F));

    private ModArmorMaterials()
    {}
}
