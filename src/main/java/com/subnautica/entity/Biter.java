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
 * It bites and leaves as every {@link Skirmisher} does, and it is the one that does so in company:
 * the game calls it a pack hunter that usually comes in twos and threes, so a pack shares its
 * quarry and a diver noticed by one is set upon by all of them. It notices from twenty blocks, the
 * game's figure and {@code mcnautica}'s alike, and it is the faster of the two, which is the
 * difference a diver feels: biters arrive from a long way off and all at once.
 *
 * <p>
 * Ten health, as the game and most donors have it. Two damage: the game's bite takes seven of a
 * diver's hundred, which is a point and a half of Minecraft's twenty, and two of the donors settle
 * on two as well.
 */
public class Biter extends Skirmisher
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
    protected boolean huntsInPacks()
    {
        return true;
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
