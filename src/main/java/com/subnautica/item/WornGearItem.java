package com.subnautica.item;

import com.subnautica.Subnautica;
import com.subnautica.registry.ModArmorMaterials;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.function.Consumer;
import java.util.function.Function;

import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Gear that is worn and drawn on the diver but is not armour: it stops no damage.
 *
 * <p>
 * The model is a GeckoLib one. GeckoLib hooks vanilla's armour layer and, for an item that hands
 * it a renderer through {@link #createGeoRenderer}, draws that instead of vanilla's armour - for
 * players, armour stands and mobs alike, in the same entity pass Iris and Sodium already handle.
 *
 * <p>
 * It extends {@link ArmorItem} although it is not armour, because of the head slot. Vanilla's head
 * layer draws any item in that slot that is not armour as its inventory icon, flat against the
 * face - which is how the rebreather looked before this class existed. As armour, the head layer
 * leaves it to the armour layer, where GeckoLib draws it. The fins follow for one rule across the
 * set, and get the right-click-to-wear and the dispenser behaviour armour has.
 *
 * <p>
 * The material is {@link ModArmorMaterials#DIVING_GEAR}, zero points of everything, and the
 * default modifiers are cleared on top of that so the tooltip does not promise "+0 Armor". A
 * subclass that wants an attribute, as the fins do, sets it on the item's properties, which take
 * precedence.
 */
public abstract class WornGearItem extends ArmorItem implements GeoItem
{
    /**
     * How the client draws a piece, handed in by {@code WornGearRendering} at startup. A function
     * set from outside rather than a renderer built here, so that this class - which a dedicated
     * server loads - names no client class. GeckoLib only asks for it while drawing, so on a server
     * it is never asked.
     */
    private static Function<WornGearItem, GeoRenderProvider> renderProviders = gear -> GeoRenderProvider.DEFAULT;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final String model;

    /**
     * @param model
     *            the name under {@code armor/} that the worn model and its texture are both found
     *            by, so the two cannot drift apart
     */
    protected WornGearItem(Type type, Properties properties, String model)
    {
        // Armour stacks to one through its durability; this gear has none, so it says so itself.
        super(ModArmorMaterials.DIVING_GEAR, type, properties.stacksTo(1));
        this.model = model;
    }

    /** Called once by the client, before anything is drawn. */
    public static void drawWith(Function<WornGearItem, GeoRenderProvider> factory)
    {
        renderProviders = factory;
    }

    /** The GeckoLib asset path the client draws this piece with. */
    public ResourceLocation wornModel()
    {
        return Subnautica.id("armor/" + model);
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer)
    {
        consumer.accept(renderProviders.apply(this));
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack)
    {
        return ItemAttributeModifiers.EMPTY;
    }

    /** Nothing moves on its own: the model follows the limb it hangs from. */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers)
    {
        // The donor's idle animation has no keyframes, so there is nothing to register.
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
