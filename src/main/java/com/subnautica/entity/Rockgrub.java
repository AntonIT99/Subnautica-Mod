package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.level.Level;

/**
 * Twenty centimetres of grub, and the smallest thing in the water.
 *
 * <p>
 * It does not flee. A grub that bolted from a diver would be a very small peeper, and the whole
 * character of the animal is that it ignores you: in Subnautica they cling to rock in the caves
 * and glow, and you swim past them rather than at them. What it does instead is stay down - left
 * to a swimming goal alone it would drift up through the water column, which is the one thing a
 * creature named for rock must not do.
 *
 * <p>
 * No light is emitted. The donors' textures glow, and a block-light source per grub is a lighting
 * decision that belongs with the biome work rather than being smuggled in with a fish.
 */
public class Rockgrub extends Fauna
{
    /**
     * How far above the seabed it tolerates before it settles back down, in blocks.
     *
     * <p>
     * Small on purpose. At two blocks, which is where this started, the grub holds station a
     * clear body length above the floor and reads as a swimming thing rather than a crawling
     * one; the whole point of the animal is that it belongs to the rock.
     */
    private static final double DRIFT = 0.4D;

    /** How far down it looks for ground, and how hard it sinks when it is too high. */
    private static final int SEARCH_DEPTH = 12;
    private static final double SINK = 0.015D;

    public Rockgrub(EntityType<? extends Rockgrub> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 2.0D).add(Attributes.MOVEMENT_SPEED, 0.4D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0D, 80));
    }

    /** How far it is above the ground under it, or -1 where there is none within reach. */
    public double heightAboveGround()
    {
        BlockPos from = blockPosition();
        for (int step = 0; step <= SEARCH_DEPTH; step++)
        {
            BlockPos at = from.below(step);
            if (!level().getBlockState(at).isAir() && !level().getBlockState(at).liquid())
            {
                return getY() - (at.getY() + 1);
            }
        }
        return -1.0D;
    }

    @Override
    public void tick()
    {
        super.tick();
        if (level().isClientSide())
        {
            return;
        }
        double above = heightAboveGround();
        if (above > DRIFT)
        {
            // A gentle sink rather than a path: the distance is usually a block or two, and a
            // water navigation reports itself arrived long before it is near the floor.
            setDeltaMovement(getDeltaMovement().add(0.0D, -SINK, 0.0D));
        }
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return RockgrubVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalRockgrubModels(), this.random);
    }
}
