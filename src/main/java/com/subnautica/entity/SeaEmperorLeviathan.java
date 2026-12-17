package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * The Sea Emperor Leviathan, the largest living thing in the game and no danger to anyone.
 *
 * <p>
 * The game keeps the one grown Sea Emperor in the Primary Containment Facility's aquarium, which
 * this mod has not built, so nothing places it: it comes from a spawn egg, and waits for the
 * structure. It keeps close to where it is put, as an animal in a tank does. The wiki gives its
 * length as 160 to 200 metres, and 180 is the middle of that.
 */
public class SeaEmperorLeviathan extends Leviathan
{
    private static final double METRES = 180.0D;

    public SeaEmperorLeviathan(EntityType<? extends SeaEmperorLeviathan> type, Level level)
    {
        super(type, level, METRES);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1024.0D).add(Attributes.MOVEMENT_SPEED, 0.25D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(3, new LeviathanPatrolGoal(this, 20.0D, 5.0D, 0.5D));
    }

    @Override
    protected float biteDamage(LivingEntity target)
    {
        return 0.0F;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return SeaEmperorLeviathanVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalSeaEmperorLeviathanModels(), this.random);
    }
}
