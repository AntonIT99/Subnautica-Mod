package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * The biter's deep-water cousin: the same body, but alone, slower, armoured and short-sighted.
 *
 * <p>
 * Every donor that drew one drew it on the biter's model, and it bites and leaves the same way.
 * What the game changes is its company: it calls the blighter more solitary and less aggressive,
 * a hunter that patrols alone, so it neither keeps with others of its kind nor passes them its
 * quarry. It was first built as a biter pack in another skin, which is what the donors' shared
 * model suggested and what the game says it is not.
 *
 * <p>
 * The game gives it a shorter aggression range than the biter, and {@code mcnautica} puts that at
 * eight blocks to the biter's twenty, which suits an animal of dark water: a blighter is something
 * you blunder into rather than something that comes for you. {@code se} gives it three armour where
 * its biter has none, and that is taken too, so the one you do meet takes longer to drive off.
 */
public class Blighter extends Skirmisher
{
    public Blighter(EntityType<? extends Blighter> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return hunterAttributes(10.0D, 0.9D, 2.0D, 3.0D);
    }

    @Override
    protected double sightRange()
    {
        return 8.0D;
    }

    @Override
    protected boolean huntsInPacks()
    {
        return false;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return BlighterVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalBlighterModels(), this.random);
    }
}
