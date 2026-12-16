package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * The quick, sharp-eyed pack hunter of the plateaus.
 *
 * <p>
 * Everything it does is {@link PackHunter}'s; what is its own is how far it sees and how fast it
 * gets there. {@code mcnautica} gives it twenty blocks of sight against the blighter's eight, and
 * the most speed of the two, which is the difference a diver feels: biters arrive from a long way
 * off and all at once.
 *
 * <p>
 * Ten health, as three of the four donors that state one agree. Two damage rather than the three
 * {@code subnautica_flow} and {@code mcnautica} give it, because a pack bites several times where
 * the bleeder bites once, and two of the donors do settle on two.
 */
public class Biter extends PackHunter
{
    public Biter(EntityType<? extends Biter> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return hunterAttributes(10.0D, 1.3D, 2.0D, 0.0D);
    }

    @Override
    protected double sightRange()
    {
        return 20.0D;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return BiterVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalBiterModels(), this.random);
    }
}
