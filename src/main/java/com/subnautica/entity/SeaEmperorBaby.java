package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.level.Level;

/**
 * A Sea Emperor Leviathan baby, newly hatched.
 *
 * <p>
 * In the game five hatch at the end of the story, give the diver the enzyme and swim out into the
 * Crater. There is no story here yet, so nothing places one: it comes from a spawn egg. It swims
 * about and takes no notice of anything, as the game's juveniles do. Five metres is an estimate;
 * the wiki gives a baby no length. It is small enough to be an ordinary creature rather than one
 * with a leviathan's body of parts.
 */
public class SeaEmperorBaby extends Fauna
{
    public SeaEmperorBaby(EntityType<? extends SeaEmperorBaby> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60.0D).add(Attributes.MOVEMENT_SPEED, 0.8D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(3, new RandomSwimmingGoal(this, 1.0D, 40));
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return SeaEmperorBabyVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalSeaEmperorBabyModels(), this.random);
    }
}
